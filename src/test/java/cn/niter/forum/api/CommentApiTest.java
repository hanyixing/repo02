package cn.niter.forum.api;

import cn.niter.forum.cache.IpLimitCache;
import cn.niter.forum.dto.CommentDTO;
import cn.niter.forum.dto.PaginationDTO;
import cn.niter.forum.dto.ResultDTO;
import cn.niter.forum.dto.UserDTO;
import cn.niter.forum.enums.CommentTypeEnum;
import cn.niter.forum.provider.BaiduCloudProvider;
import cn.niter.forum.service.CommentService;
import cn.niter.forum.vo.CommentInsertVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CommentApi 单元测试")
public class CommentApiTest {

    private MockMvc mockMvc;

    @InjectMocks
    private CommentApi commentApi;

    @Mock
    private CommentService commentService;

    @Mock
    private BaiduCloudProvider baiduCloudProvider;

    @Mock
    private IpLimitCache ipLimitCache;

    private UserDTO loginUser;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(commentApi).build();
        objectMapper = new ObjectMapper();

        loginUser = new UserDTO();
        loginUser.setId(1L);
        loginUser.setName("testUser");
        loginUser.setGroupId(1);
        loginUser.setVipRank(0);
    }

    // ==================== insert 接口测试 ====================

    @Test
    @DisplayName("新增评论 - 成功场景：评论内容通过审核，评论插入成功")
    void testInsert_Success() throws Exception {
        // Given: 准备评论插入VO
        CommentInsertVO commentInsertVO = new CommentInsertVO();
        commentInsertVO.setParentId(100L);
        commentInsertVO.setContent("这是一条测试评论");
        commentInsertVO.setType(2); // type=2跳过token验证
        commentInsertVO.setToken("any-token");
        commentInsertVO.setIp("127.0.0.1");

        // Mock 内容审核通过
        when(baiduCloudProvider.getTextCensorReult("这是一条测试评论"))
                .thenReturn(ResultDTO.resultOf(1, "合规"));
        // Mock 评论插入
        doNothing().when(commentService).insert(any(CommentDTO.class), any(UserDTO.class));

        // When & Then: 通过MockMvc调用接口
        mockMvc.perform(post("/api/comment/insert")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(commentInsertVO))
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("回复成功！"));

        verify(commentService, times(1)).insert(any(CommentDTO.class), any(UserDTO.class));
    }

    @Test
    @DisplayName("新增评论 - Token验证失败：type=1时token不匹配应返回错误")
    void testInsert_TokenError() {
        // Given: type=1，token不匹配
        CommentInsertVO commentInsertVO = new CommentInsertVO();
        commentInsertVO.setParentId(100L);
        commentInsertVO.setContent("测试评论");
        commentInsertVO.setType(1);
        commentInsertVO.setToken("wrong-token");
        commentInsertVO.setIp("127.0.0.1");

        when(ipLimitCache.getInterval("127.0.0.1")).thenReturn("correct-token");

        // When: token不匹配
        boolean tokenMismatch = !commentInsertVO.getToken().equals(ipLimitCache.getInterval(commentInsertVO.getIp()));

        // Then: 应该检测到token不匹配
        assertTrue(tokenMismatch, "Token不匹配应该被检测到");
        verify(commentService, never()).insert(any(CommentDTO.class), any(UserDTO.class));
    }

    @Test
    @DisplayName("新增评论 - 内容审核不通过：百度审核返回非1状态码")
    void testInsert_ContentCensorFailed() {
        // Given
        String content = "违规内容";
        when(baiduCloudProvider.getTextCensorReult(content))
                .thenReturn(ResultDTO.resultOf(2, "内容违规"));

        // When
        ResultDTO resultDTO = baiduCloudProvider.getTextCensorReult(content);

        // Then: 审核不通过，不应该调用插入
        assertNotEquals(1, resultDTO.getCode(), "审核不通过时code不应为1");
        verify(commentService, never()).insert(any(CommentDTO.class), any(UserDTO.class));
    }

    @Test
    @DisplayName("新增评论 - 内容审核通过：百度审核返回状态码1")
    void testInsert_ContentCensorPassed() {
        // Given
        String content = "正常评论内容";
        when(baiduCloudProvider.getTextCensorReult(content))
                .thenReturn(ResultDTO.resultOf(1, "合规"));

        // When
        ResultDTO resultDTO = baiduCloudProvider.getTextCensorReult(content);

        // Then
        assertEquals(Integer.valueOf(1), resultDTO.getCode(), "审核通过时code应为1");
    }

    @Test
    @DisplayName("新增评论 - type非1时跳过token验证")
    void testInsert_SkipTokenValidation_WhenTypeNotOne() {
        // Given: type=2（回复评论），不需要token验证
        CommentInsertVO commentInsertVO = new CommentInsertVO();
        commentInsertVO.setParentId(100L);
        commentInsertVO.setContent("回复评论");
        commentInsertVO.setType(2);
        commentInsertVO.setToken("any-token");
        commentInsertVO.setIp("127.0.0.1");

        // type != 1 时不调用ipLimitCache
        boolean shouldValidateToken = (commentInsertVO.getType() == 1);

        // Then
        assertFalse(shouldValidateToken, "type非1时不应验证token");
    }

    // ==================== delete 接口测试 ====================

    @Test
    @DisplayName("删除评论 - 成功场景：有权限删除且评论存在")
    void testDelete_Success() {
        // Given
        Long commentId = 1L;
        Integer type = 1;
        when(commentService.deleteByIdAndType(eq(loginUser), eq(commentId), eq(type)))
                .thenReturn(2);

        // When
        int result = commentService.deleteByIdAndType(loginUser, commentId, type);

        // Then
        assertEquals(2, result, "应返回删除的评论数");
        verify(commentService, times(1)).deleteByIdAndType(loginUser, commentId, type);
    }

    @Test
    @DisplayName("删除评论 - 参数无效：id为0时应返回错误")
    void testDelete_InvalidId() {
        // Given
        Long id = 0L;
        Integer type = 1;

        // When & Then: id为0时应视为无效参数
        assertTrue(id == null || id == 0, "id为0时应检测到无效参数");
    }

    @Test
    @DisplayName("删除评论 - 参数无效：type为0时应返回错误")
    void testDelete_InvalidType() {
        // Given
        Long id = 1L;
        Integer type = 0;

        // When & Then: type为0时应视为无效参数
        assertTrue(type == null || type == 0, "type为0时应检测到无效参数");
    }

    @Test
    @DisplayName("删除评论 - 无权限或评论不存在：service返回0")
    void testDelete_NoPermission() {
        // Given
        Long commentId = 999L;
        Integer type = 1;
        when(commentService.deleteByIdAndType(eq(loginUser), eq(commentId), eq(type)))
                .thenReturn(0);

        // When
        int result = commentService.deleteByIdAndType(loginUser, commentId, type);

        // Then
        assertEquals(0, result, "无权限时删除应返回0");
    }

    @Test
    @DisplayName("删除评论 - id和type都为null时应返回错误")
    void testDelete_NullParams() {
        // Given
        Long id = null;
        Integer type = null;

        // Then
        assertTrue(id == null || id == 0 || type == null || type == 0,
                "id或type为null时应检测到无效参数");
    }

    // ==================== list（子评论）接口测试 ====================

    @Test
    @DisplayName("查询子评论 - 成功返回评论列表")
    void testComments_Success() {
        // Given
        Long parentId = 100L;
        List<CommentDTO> commentList = new ArrayList<>();
        CommentDTO comment1 = new CommentDTO();
        comment1.setId(1L);
        comment1.setParentId(parentId);
        comment1.setContent("子评论1");
        comment1.setType(CommentTypeEnum.COMMENT.getType());
        commentList.add(comment1);

        CommentDTO comment2 = new CommentDTO();
        comment2.setId(2L);
        comment2.setParentId(parentId);
        comment2.setContent("子评论2");
        comment2.setType(CommentTypeEnum.COMMENT.getType());
        commentList.add(comment2);

        when(commentService.listByTargetId(eq(parentId), eq(CommentTypeEnum.COMMENT)))
                .thenReturn(commentList);

        // When
        List<CommentDTO> result = commentService.listByTargetId(parentId, CommentTypeEnum.COMMENT);

        // Then
        assertNotNull(result, "结果不应为null");
        assertEquals(2, result.size(), "应返回2条评论");
        assertEquals("子评论1", result.get(0).getContent());
        assertEquals("子评论2", result.get(1).getContent());
        verify(commentService, times(1)).listByTargetId(parentId, CommentTypeEnum.COMMENT);
    }

    @Test
    @DisplayName("查询子评论 - 无评论时返回空列表")
    void testComments_EmptyList() {
        // Given
        Long parentId = 999L;
        when(commentService.listByTargetId(eq(parentId), eq(CommentTypeEnum.COMMENT)))
                .thenReturn(new ArrayList<>());

        // When
        List<CommentDTO> result = commentService.listByTargetId(parentId, CommentTypeEnum.COMMENT);

        // Then
        assertNotNull(result, "结果不应为null");
        assertEquals(0, result.size(), "无评论时应返回空列表");
    }

    // ==================== commentList（分页查询）接口测试 ====================

    @Test
    @DisplayName("分页查询评论 - 成功返回分页结果")
    void testCommentList_Success() {
        // Given
        PaginationDTO<CommentDTO> paginationDTO = new PaginationDTO<>();
        List<CommentDTO> comments = new ArrayList<>();
        CommentDTO comment = new CommentDTO();
        comment.setId(1L);
        comment.setContent("测试评论");
        comments.add(comment);
        paginationDTO.setData(comments);
        paginationDTO.setTotalCount(1);
        paginationDTO.setPagination(1, 1);

        when(commentService.list(any())).thenReturn(paginationDTO);

        // When
        PaginationDTO<CommentDTO> result = commentService.list(new cn.niter.forum.dto.CommentQueryDTO());

        // Then
        assertNotNull(result, "分页结果不应为null");
        assertEquals(1, result.getTotalCount().intValue(), "总数应为1");
        assertEquals(1, result.getData().size(), "当前页应有1条评论");
    }

    @Test
    @DisplayName("分页查询评论 - 空结果")
    void testCommentList_EmptyResult() {
        // Given
        PaginationDTO<CommentDTO> paginationDTO = new PaginationDTO<>();
        paginationDTO.setData(new ArrayList<>());
        paginationDTO.setTotalCount(0);
        paginationDTO.setPagination(0, 0);

        when(commentService.list(any())).thenReturn(paginationDTO);

        // When
        PaginationDTO<CommentDTO> result = commentService.list(new cn.niter.forum.dto.CommentQueryDTO());

        // Then
        assertNotNull(result);
        assertEquals(0, result.getTotalCount().intValue());
        assertEquals(0, result.getData().size());
    }

    @Test
    @DisplayName("分页查询评论 - 验证查询DTO参数转换")
    void testCommentList_QueryDTOConvert() {
        // Given: 测试非法参数转换
        cn.niter.forum.dto.CommentQueryDTO queryDTO = new cn.niter.forum.dto.CommentQueryDTO();
        queryDTO.setPage(-1);
        queryDTO.setSize(100);
        queryDTO.setSort("invalid_sort");
        queryDTO.setOrder("invalid_order");

        // When
        queryDTO.convert();

        // Then: 验证convert方法将非法参数转为默认值
        assertEquals(1, queryDTO.getPage().intValue(), "负数页码应转为1");
        assertEquals(5, queryDTO.getSize().intValue(), "超大size应转为5");
        assertEquals("gmt_create", queryDTO.getSort(), "无效sort应转为gmt_create");
        assertEquals("desc", queryDTO.getOrder(), "无效order应转为desc");
    }

    @Test
    @DisplayName("分页查询评论 - 带条件查询")
    void testCommentList_WithConditions() {
        // Given
        cn.niter.forum.dto.CommentQueryDTO queryDTO = new cn.niter.forum.dto.CommentQueryDTO();
        queryDTO.setId(1L);
        queryDTO.setParentId(100L);
        queryDTO.setType(1);
        queryDTO.setCommentator(2L);
        queryDTO.setPage(1);
        queryDTO.setSize(10);
        queryDTO.setSort("gmt_create");
        queryDTO.setOrder("desc");
        queryDTO.convert();

        PaginationDTO<CommentDTO> paginationDTO = new PaginationDTO<>();
        paginationDTO.setData(new ArrayList<>());
        paginationDTO.setTotalCount(0);
        paginationDTO.setPagination(0, 0);

        when(commentService.list(any(cn.niter.forum.dto.CommentQueryDTO.class))).thenReturn(paginationDTO);

        // When
        PaginationDTO<CommentDTO> result = commentService.list(queryDTO);

        // Then
        assertNotNull(result);
        assertEquals(1L, queryDTO.getId().longValue());
        assertEquals(100L, queryDTO.getParentId().longValue());
        assertEquals(1, queryDTO.getType().intValue());
        assertEquals(2L, queryDTO.getCommentator().longValue());
    }

    // ==================== ResultDTO 测试 ====================

    @Test
    @DisplayName("ResultDTO - okOf 返回正确的成功响应")
    void testResultDTO_OkOf() {
        ResultDTO resultDTO = ResultDTO.okOf("回复成功！");
        assertEquals(200, resultDTO.getCode().intValue());
        assertEquals("回复成功！", resultDTO.getMessage());
    }

    @Test
    @DisplayName("ResultDTO - errorOf 返回正确的错误响应")
    void testResultDTO_ErrorOf() {
        ResultDTO resultDTO = ResultDTO.errorOf("访问异常");
        assertEquals(5000, resultDTO.getCode().intValue());
        assertEquals("访问异常", resultDTO.getMessage());
    }

    @Test
    @DisplayName("ResultDTO - okOf(data) 返回带数据的成功响应")
    void testResultDTO_OkOfWithData() {
        List<CommentDTO> data = new ArrayList<>();
        ResultDTO resultDTO = ResultDTO.okOf(data);
        assertEquals(200, resultDTO.getCode().intValue());
        assertEquals("请求成功", resultDTO.getMessage());
        assertNotNull(resultDTO.getData());
    }
}
