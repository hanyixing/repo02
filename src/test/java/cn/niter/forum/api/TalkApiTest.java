package cn.niter.forum.api;

import cn.niter.forum.cache.IpLimitCache;
import cn.niter.forum.dto.ResultDTO;
import cn.niter.forum.dto.TalkDTO;
import cn.niter.forum.dto.UserDTO;
import cn.niter.forum.exception.CustomizeErrorCode;
import cn.niter.forum.provider.BaiduCloudProvider;
import cn.niter.forum.service.TalkService;
import cn.niter.forum.vo.TalkInsertVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.servlet.http.HttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link TalkApi} 功能测试（说说接口）。
 * <p>覆盖说说发布的 token 校验、内容审核、落库成败分支以及删除流程，不加载 Spring 上下文。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TalkApi 功能测试（说说接口）")
class TalkApiTest {

    @Mock
    private BaiduCloudProvider baiduCloudProvider;
    @Mock
    private TalkService talkService;
    @Mock
    private IpLimitCache ipLimitCache;
    @Mock
    private HttpServletRequest request;

    @InjectMocks
    private TalkApi talkApi;

    private UserDTO loginUser;

    @BeforeEach
    void setUp() {
        loginUser = new UserDTO();
        loginUser.setId(1L);
        loginUser.setName("tester");
        loginUser.setGroupId(1);
    }

    private TalkInsertVO buildVO() {
        TalkInsertVO vo = new TalkInsertVO();
        vo.setDescription("今天天气不错");
        vo.setType(1);
        vo.setToken("client-token");
        vo.setIp("1.1.1.1");
        return vo;
    }

    @Test
    @DisplayName("发布说说-成功：token 与审核均通过且落库成功")
    void insert_success() {
        when(request.getAttribute("loginUser")).thenReturn(loginUser);
        when(ipLimitCache.getInterval("1.1.1.1")).thenReturn("client-token");
        when(baiduCloudProvider.getTextCensorReult(anyString())).thenReturn(ResultDTO.resultOf(1, "通过"));
        when(talkService.insert(any(TalkDTO.class))).thenReturn(1);

        TalkInsertVO vo = buildVO();
        Object result = talkApi.insert(vo, request);

        assertSame(vo, ((ResultDTO) result).getData());
        verify(talkService).insert(any(TalkDTO.class));
    }

    @Test
    @DisplayName("发布说说-token 错误：返回 TOKEN_ERROR，不审核不落库")
    void insert_tokenError() {
        when(request.getAttribute("loginUser")).thenReturn(loginUser);
        when(ipLimitCache.getInterval("1.1.1.1")).thenReturn("other-token");

        Object result = talkApi.insert(buildVO(), request);

        assertEquals(CustomizeErrorCode.TOKEN_ERROR.getCode(), ((ResultDTO) result).getCode());
        verify(baiduCloudProvider, never()).getTextCensorReult(anyString());
        verify(talkService, never()).insert(any());
    }

    @Test
    @DisplayName("发布说说-审核未通过：返回审核结果，不落库")
    void insert_censorRejected() {
        when(request.getAttribute("loginUser")).thenReturn(loginUser);
        when(ipLimitCache.getInterval("1.1.1.1")).thenReturn("client-token");
        ResultDTO censor = ResultDTO.resultOf(2, "包含敏感词");
        when(baiduCloudProvider.getTextCensorReult(anyString())).thenReturn(censor);

        Object result = talkApi.insert(buildVO(), request);

        assertSame(censor, result);
        verify(talkService, never()).insert(any());
    }

    @Test
    @DisplayName("发布说说-落库失败：service 返回 0 时提示发布失败")
    void insert_persistFailed() {
        when(request.getAttribute("loginUser")).thenReturn(loginUser);
        when(ipLimitCache.getInterval("1.1.1.1")).thenReturn("client-token");
        when(baiduCloudProvider.getTextCensorReult(anyString())).thenReturn(ResultDTO.resultOf(1, "通过"));
        when(talkService.insert(any(TalkDTO.class))).thenReturn(0);

        Object result = talkApi.insert(buildVO(), request);

        assertEquals("发布失败", ((ResultDTO) result).getMessage());
    }

    @Test
    @DisplayName("删除说说-非法参数：id 为 0 返回校验错误")
    void delete_invalidParam() {
        when(request.getAttribute("loginUser")).thenReturn(loginUser);

        Object result = talkApi.delQuestionById(request, 0L);

        assertEquals(CustomizeErrorCode.VALIDATE_ERROR.getCode(), ((ResultDTO) result).getCode());
        verify(talkService, never()).deleteByPrimaryKey(anyLong());
    }

    @Test
    @DisplayName("删除说说-不存在：service 返回 0 时提示未找到")
    void delete_notFound() {
        when(request.getAttribute("loginUser")).thenReturn(loginUser);
        when(talkService.deleteByPrimaryKey(5L)).thenReturn(0);

        Object result = talkApi.delQuestionById(request, 5L);

        assertEquals(CustomizeErrorCode.TALK_NOT_FOUND.getCode(), ((ResultDTO) result).getCode());
    }

    @Test
    @DisplayName("删除说说-成功：返回删除条数")
    void delete_success() {
        when(request.getAttribute("loginUser")).thenReturn(loginUser);
        when(talkService.deleteByPrimaryKey(5L)).thenReturn(1);

        Object result = talkApi.delQuestionById(request, 5L);

        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(200, resultDTO.getCode().intValue());
        assertEquals("恭喜您，成功删除1条帖子！", resultDTO.getMessage());
    }
}
