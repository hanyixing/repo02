package cn.niter.forum.api;

import cn.niter.forum.cache.IpLimitCache;
import cn.niter.forum.dto.CommentDTO;
import cn.niter.forum.dto.PaginationDTO;
import cn.niter.forum.dto.ResultDTO;
import cn.niter.forum.dto.UserDTO;
import cn.niter.forum.enums.CommentTypeEnum;
import cn.niter.forum.exception.CustomizeErrorCode;
import cn.niter.forum.provider.BaiduCloudProvider;
import cn.niter.forum.service.CommentService;
import cn.niter.forum.vo.CommentInsertVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link CommentApi} 单元测试。
 * <p>使用 Mockito 隔离 service/provider/cache 依赖，覆盖评论审核、落库与删除流程，不加载 Spring 上下文。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CommentApi 单元测试")
class CommentApiTest {

    @Mock
    private CommentService commentService;
    @Mock
    private BaiduCloudProvider baiduCloudProvider;
    @Mock
    private IpLimitCache ipLimitCache;
    @Mock
    private HttpServletRequest request;

    @InjectMocks
    private CommentApi commentApi;

    private UserDTO loginUser;

    @BeforeEach
    void setUp() {
        loginUser = new UserDTO();
        loginUser.setId(1L);
        loginUser.setName("tester");
        loginUser.setGroupId(1);
    }

    private CommentInsertVO buildVO(Integer type) {
        CommentInsertVO vo = new CommentInsertVO();
        vo.setParentId(100L);
        vo.setContent("一条正常评论");
        vo.setType(type);
        vo.setToken("client-token");
        vo.setIp("1.1.1.1");
        return vo;
    }

    @Test
    @DisplayName("新增评论-成功：审核通过后落库并返回成功")
    void insert_success() {
        when(request.getAttribute("loginUser")).thenReturn(loginUser);
        when(baiduCloudProvider.getTextCensorReult(anyString())).thenReturn(ResultDTO.resultOf(1, "通过"));

        CommentInsertVO vo = buildVO(2); // type != 1，跳过 token 校验

        Object result = commentApi.insert(vo, request);

        assertTrue(result instanceof ResultDTO);
        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(200, resultDTO.getCode().intValue());
        assertEquals("回复成功！", resultDTO.getMessage());

        ArgumentCaptor<CommentDTO> captor = ArgumentCaptor.forClass(CommentDTO.class);
        verify(commentService).insert(captor.capture(), eq(loginUser));
        CommentDTO inserted = captor.getValue();
        assertEquals(loginUser.getId(), inserted.getCommentator());
        assertEquals("一条正常评论", inserted.getContent());
        assertEquals(100L, inserted.getParentId().longValue());
    }

    @Test
    @DisplayName("新增评论-审核未通过：直接返回审核结果，不落库")
    void insert_censorRejected() {
        when(request.getAttribute("loginUser")).thenReturn(loginUser);
        ResultDTO censor = ResultDTO.resultOf(2, "包含敏感词");
        when(baiduCloudProvider.getTextCensorReult(anyString())).thenReturn(censor);

        Object result = commentApi.insert(buildVO(2), request);

        assertSame(censor, result);
        verify(commentService, never()).insert(any(), any());
    }

    @Test
    @DisplayName("新增评论-token 错误：返回 TOKEN_ERROR，不触发审核与落库")
    void insert_tokenError() {
        when(request.getAttribute("loginUser")).thenReturn(loginUser);
        when(ipLimitCache.getInterval(anyString())).thenReturn("server-token");

        CommentInsertVO vo = buildVO(1); // type == 1 触发 token 校验，且 token 不匹配

        Object result = commentApi.insert(vo, request);

        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(CustomizeErrorCode.TOKEN_ERROR.getCode(), resultDTO.getCode());
        verify(baiduCloudProvider, never()).getTextCensorReult(anyString());
        verify(commentService, never()).insert(any(), any());
    }

    @Test
    @DisplayName("删除评论-非法参数：id 为 0 返回访问异常")
    void delete_invalidParam() {
        Object result = commentApi.deleteByIdAndType(request, 0L, 0);

        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals("访问异常", resultDTO.getMessage());
        verify(commentService, never()).deleteByIdAndType(any(), anyLong(), anyInt());
    }

    @Test
    @DisplayName("删除评论-无可删除：service 返回 0 时提示无权删除")
    void delete_nothingDeleted() {
        when(request.getAttribute("loginUser")).thenReturn(loginUser);
        when(commentService.deleteByIdAndType(any(), eq(5L), eq(1))).thenReturn(0);

        Object result = commentApi.deleteByIdAndType(request, 5L, 1);

        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals("哎呀，该评论已删除或您无权删除！", resultDTO.getMessage());
    }

    @Test
    @DisplayName("删除评论-成功：返回删除条数")
    void delete_success() {
        when(request.getAttribute("loginUser")).thenReturn(loginUser);
        when(commentService.deleteByIdAndType(any(), eq(5L), eq(1))).thenReturn(3);

        Object result = commentApi.deleteByIdAndType(request, 5L, 1);

        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(200, resultDTO.getCode().intValue());
        assertEquals("恭喜您，成功删除3条评论及子评论！", resultDTO.getMessage());
    }

    @Test
    @DisplayName("查询子评论：包装 service 返回的列表")
    void comments_returnsList() {
        List<CommentDTO> list = Collections.singletonList(new CommentDTO());
        when(commentService.listByTargetId(7L, CommentTypeEnum.COMMENT)).thenReturn(list);

        ResultDTO<List<CommentDTO>> result = commentApi.comments(7L);

        assertEquals(200, result.getCode().intValue());
        assertSame(list, result.getData());
    }

    @Test
    @DisplayName("查询评论：构建查询条件并委托给 service")
    void commentList_delegates() {
        PaginationDTO pagination = new PaginationDTO();
        when(commentService.list(any())).thenReturn(pagination);

        Object result = commentApi.commentList(null, null, null, null, 1, 10, "gmt_create", "desc");

        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(200, resultDTO.getCode().intValue());
        assertSame(pagination, resultDTO.getData());
        verify(commentService).list(any());
    }
}
