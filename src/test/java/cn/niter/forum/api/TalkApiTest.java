package cn.niter.forum.api;

import cn.niter.forum.cache.IpLimitCache;
import cn.niter.forum.dto.*;
import cn.niter.forum.exception.CustomizeErrorCode;
import cn.niter.forum.model.Talk;
import cn.niter.forum.provider.BaiduCloudProvider;
import cn.niter.forum.service.TalkService;
import cn.niter.forum.vo.TalkInsertVO;
import cn.niter.forum.vo.TalkVO;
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

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TalkApi 测试")
public class TalkApiTest {

    private MockMvc mockMvc;

    @InjectMocks
    private TalkApi talkApi;

    @Mock
    private TalkService talkService;

    @Mock
    private BaiduCloudProvider baiduCloudProvider;

    @Mock
    private IpLimitCache ipLimitCache;

    private UserDTO loginUser;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(talkApi).build();
        objectMapper = new ObjectMapper();

        loginUser = new UserDTO();
        loginUser.setId(1L);
        loginUser.setName("testUser");
        loginUser.setGroupId(1);
        loginUser.setVipRank(0);
    }

    // ==================== insert 接口测试 ====================

    @Test
    @DisplayName("新增说说 - 成功场景：内容审核通过并发布成功")
    void testInsert_Success() throws Exception {
        // Given
        TalkInsertVO talkInsertVO = new TalkInsertVO();
        talkInsertVO.setDescription("这是一条测试说说");
        talkInsertVO.setType(1);
        talkInsertVO.setToken("valid-token");
        talkInsertVO.setIp("127.0.0.1");

        when(ipLimitCache.getInterval("127.0.0.1")).thenReturn("valid-token");
        when(baiduCloudProvider.getTextCensorReult("这是一条测试说说"))
                .thenReturn(ResultDTO.resultOf(1, "合规"));
        when(talkService.insert(any(TalkDTO.class))).thenReturn(1);

        // When & Then
        mockMvc.perform(post("/api/talk/insert")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(talkInsertVO))
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(talkService, times(1)).insert(any(TalkDTO.class));
    }

    @Test
    @DisplayName("新增说说 - Token验证失败")
    void testInsert_TokenError() throws Exception {
        // Given
        TalkInsertVO talkInsertVO = new TalkInsertVO();
        talkInsertVO.setDescription("测试说说");
        talkInsertVO.setType(1);
        talkInsertVO.setToken("wrong-token");
        talkInsertVO.setIp("127.0.0.1");

        when(ipLimitCache.getInterval("127.0.0.1")).thenReturn("correct-token");

        // When & Then: token不匹配应返回token错误
        mockMvc.perform(post("/api/talk/insert")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(talkInsertVO))
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(CustomizeErrorCode.TOKEN_ERROR.getCode()));

        verify(talkService, never()).insert(any(TalkDTO.class));
    }

    @Test
    @DisplayName("新增说说 - 内容审核不通过")
    void testInsert_ContentCensorFailed() throws Exception {
        // Given
        TalkInsertVO talkInsertVO = new TalkInsertVO();
        talkInsertVO.setDescription("违规内容");
        talkInsertVO.setType(1);
        talkInsertVO.setToken("valid-token");
        talkInsertVO.setIp("127.0.0.1");

        when(ipLimitCache.getInterval("127.0.0.1")).thenReturn("valid-token");
        when(baiduCloudProvider.getTextCensorReult("违规内容"))
                .thenReturn(ResultDTO.resultOf(2, "内容违规"));

        // When & Then
        mockMvc.perform(post("/api/talk/insert")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(talkInsertVO))
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(2));

        verify(talkService, never()).insert(any(TalkDTO.class));
    }

    @Test
    @DisplayName("新增说说 - 发布失败（service返回0）")
    void testInsert_PublishFailed() throws Exception {
        // Given
        TalkInsertVO talkInsertVO = new TalkInsertVO();
        talkInsertVO.setDescription("发布失败的说说");
        talkInsertVO.setType(1);
        talkInsertVO.setToken("valid-token");
        talkInsertVO.setIp("127.0.0.1");

        when(ipLimitCache.getInterval("127.0.0.1")).thenReturn("valid-token");
        when(baiduCloudProvider.getTextCensorReult("发布失败的说说"))
                .thenReturn(ResultDTO.resultOf(1, "合规"));
        when(talkService.insert(any(TalkDTO.class))).thenReturn(0);

        // When & Then
        mockMvc.perform(post("/api/talk/insert")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(talkInsertVO))
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(5000))
                .andExpect(jsonPath("$.message").value("发布失败"));
    }

    @Test
    @DisplayName("新增说说 - TalkDTO属性设置验证")
    void testInsert_TalkDTOProperties() {
        // Given
        TalkInsertVO talkInsertVO = new TalkInsertVO();
        talkInsertVO.setDescription("测试内容");
        talkInsertVO.setType(1);
        talkInsertVO.setImages("img1.jpg,img2.jpg");
        talkInsertVO.setVideo("video.mp4");

        // When: 模拟Controller中的属性复制
        TalkDTO talkDTO = new TalkDTO();
        org.springframework.beans.BeanUtils.copyProperties(talkInsertVO, talkDTO);
        talkDTO.setGmtCreate(System.currentTimeMillis());
        talkDTO.setGmtModified(talkDTO.getGmtCreate());
        talkDTO.setGmtLatestComment(talkDTO.getGmtCreate());
        talkDTO.setUser(loginUser);

        // Then
        assertEquals("测试内容", talkDTO.getDescription());
        assertEquals(1, talkDTO.getType().intValue());
        assertEquals("img1.jpg,img2.jpg", talkDTO.getImages());
        assertEquals("video.mp4", talkDTO.getVideo());
        assertNotNull(talkDTO.getGmtCreate());
        assertEquals(loginUser, talkDTO.getUser());
    }

    // ==================== list 接口测试 ====================

    @Test
    @DisplayName("查询说说列表 - 成功返回分页结果")
    void testList_Success() throws Exception {
        // Given
        PaginationDTO<TalkVO> paginationDTO = new PaginationDTO<>();
        List<TalkVO> talks = new ArrayList<>();
        TalkVO talkVO = new TalkVO();
        talkVO.setId(1L);
        talkVO.setDescription("测试说说");
        talkVO.setType(1);
        talkVO.setUser(loginUser);
        talks.add(talkVO);
        paginationDTO.setData(talks);
        paginationDTO.setTotalCount(1);
        paginationDTO.setPagination(1, 1);

        when(talkService.list(any(TalkQueryDTO.class), isNull())).thenReturn(paginationDTO);

        // When & Then
        mockMvc.perform(get("/api/talk/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.totalCount").value(1));
    }

    @Test
    @DisplayName("查询说说列表 - 空结果")
    void testList_EmptyResult() throws Exception {
        // Given
        PaginationDTO<TalkVO> paginationDTO = new PaginationDTO<>();
        paginationDTO.setData(new ArrayList<>());
        paginationDTO.setTotalCount(0);
        paginationDTO.setPagination(0, 0);

        when(talkService.list(any(TalkQueryDTO.class), isNull())).thenReturn(paginationDTO);

        // When & Then
        mockMvc.perform(get("/api/talk/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.totalCount").value(0));
    }

    @Test
    @DisplayName("查询说说列表 - 带条件查询")
    void testList_WithConditions() throws Exception {
        // Given
        PaginationDTO<TalkVO> paginationDTO = new PaginationDTO<>();
        List<TalkVO> talks = new ArrayList<>();
        TalkVO talkVO = new TalkVO();
        talkVO.setId(1L);
        talkVO.setDescription("指定用户的说说");
        talkVO.setUser(loginUser);
        talks.add(talkVO);
        paginationDTO.setData(talks);
        paginationDTO.setTotalCount(1);
        paginationDTO.setPagination(1, 1);

        when(talkService.list(any(TalkQueryDTO.class), isNull())).thenReturn(paginationDTO);

        // When & Then
        mockMvc.perform(get("/api/talk/list")
                .param("id", "1")
                .param("type", "1")
                .param("creator", "1")
                .param("page", "1")
                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("查询说说 - TalkQueryDTO参数转换")
    void testList_QueryDTOConvert() {
        TalkQueryDTO queryDTO = new TalkQueryDTO();
        queryDTO.setPage(-1);
        queryDTO.setSize(100);
        queryDTO.setSort("invalid");
        queryDTO.setOrder("invalid");
        queryDTO.convert();

        assertEquals(1, queryDTO.getPage().intValue());
        assertEquals(5, queryDTO.getSize().intValue());
        assertEquals("gmt_latest_comment", queryDTO.getSort(), "说说默认排序字段应为gmt_latest_comment");
        assertEquals("desc", queryDTO.getOrder());
    }

    @Test
    @DisplayName("查询说说 - TalkQueryDTO合法排序字段")
    void testList_QueryDTOValidSort() {
        TalkQueryDTO queryDTO = new TalkQueryDTO();
        queryDTO.setSort("gmt_modified");
        queryDTO.setOrder("asc");
        queryDTO.convert();

        assertEquals("gmt_modified", queryDTO.getSort());
        assertEquals("asc", queryDTO.getOrder());
    }

    @Test
    @DisplayName("查询说说 - gmt_latest_comment排序字段")
    void testList_QueryDTOLatestCommentSort() {
        TalkQueryDTO queryDTO = new TalkQueryDTO();
        queryDTO.setSort("gmt_latest_comment");
        queryDTO.convert();

        assertEquals("gmt_latest_comment", queryDTO.getSort());
    }

    // ==================== delete 接口测试 ====================

    @Test
    @DisplayName("删除说说 - 成功删除")
    void testDelete_Success() throws Exception {
        // Given
        when(talkService.deleteByPrimaryKey(1L)).thenReturn(1);

        // When & Then
        mockMvc.perform(delete("/api/talk/delete")
                .param("id", "1")
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("恭喜您，成功删除1条帖子！"));
    }

    @Test
    @DisplayName("删除说说 - id为0时参数校验失败")
    void testDelete_InvalidId() throws Exception {
        // When & Then: id=0应返回参数校验失败
        mockMvc.perform(delete("/api/talk/delete")
                .param("id", "0")
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(CustomizeErrorCode.VALIDATE_ERROR.getCode()));

        verify(talkService, never()).deleteByPrimaryKey(anyLong());
    }

    @Test
    @DisplayName("删除说说 - 说说不存在")
    void testDelete_NotFound() throws Exception {
        // Given
        when(talkService.deleteByPrimaryKey(999L)).thenReturn(0);

        // When & Then
        mockMvc.perform(delete("/api/talk/delete")
                .param("id", "999")
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(CustomizeErrorCode.TALK_NOT_FOUND.getCode()));
    }

    @Test
    @DisplayName("删除说说 - id为null时使用默认值0")
    void testDelete_NullId() throws Exception {
        // When & Then: 不传id参数时使用默认值0，应返回参数校验失败
        mockMvc.perform(delete("/api/talk/delete")
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(CustomizeErrorCode.VALIDATE_ERROR.getCode()));
    }

    // ==================== set 接口测试 ====================

    @Test
    @DisplayName("设置说说 - id为0时参数校验失败")
    void testSet_InvalidId() throws Exception {
        // When & Then
        mockMvc.perform(post("/api/talk/set")
                .param("id", "0")
                .param("field", "stick")
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(CustomizeErrorCode.VALIDATE_ERROR.getCode()));
    }

    @Test
    @DisplayName("设置说说 - field为null时参数校验失败")
    void testSet_NullField() throws Exception {
        // When & Then
        mockMvc.perform(post("/api/talk/set")
                .param("id", "1")
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(CustomizeErrorCode.VALIDATE_ERROR.getCode()));
    }

    @Test
    @DisplayName("设置说说 - 说说不存在")
    void testSet_TalkNotFound() throws Exception {
        // Given
        PaginationDTO paginationDTO = new PaginationDTO<>();
        paginationDTO.setData(new ArrayList<>());
        paginationDTO.setTotalCount(0);
        paginationDTO.setPagination(0, 0);

        when(talkService.list(any(TalkQueryDTO.class), isNull())).thenReturn(paginationDTO);

        // When & Then
        mockMvc.perform(post("/api/talk/set")
                .param("id", "999")
                .param("field", "stick")
                .param("rank", "1")
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(CustomizeErrorCode.TALK_NOT_FOUND.getCode()));
    }

    // ==================== TalkInsertVO 测试 ====================

    @Test
    @DisplayName("TalkInsertVO - 属性设置和获取正确")
    void testTalkInsertVO_Properties() {
        TalkInsertVO vo = new TalkInsertVO();
        vo.setDescription("测试说说内容");
        vo.setType(1);
        vo.setImages("img1.jpg,img2.jpg");
        vo.setVideo("video.mp4");
        vo.setToken("test-token");
        vo.setIp("192.168.1.1");

        assertEquals("测试说说内容", vo.getDescription());
        assertEquals(1, vo.getType().intValue());
        assertEquals("img1.jpg,img2.jpg", vo.getImages());
        assertEquals("video.mp4", vo.getVideo());
        assertEquals("test-token", vo.getToken());
        assertEquals("192.168.1.1", vo.getIp());
    }

    // ==================== TalkVO 测试 ====================

    @Test
    @DisplayName("TalkVO - 状态标记属性")
    void testTalkVO_StatusFlags() {
        TalkVO talkVO = new TalkVO();
        talkVO.setSticky(true);
        talkVO.setEssence(true);
        talkVO.setFavorite(false);
        talkVO.setEdited(true);
        talkVO.setCanDelete(true);
        talkVO.setCanEdit(true);

        assertTrue(talkVO.isSticky());
        assertTrue(talkVO.isEssence());
        assertFalse(talkVO.isFavorite());
        assertTrue(talkVO.isEdited());
        assertTrue(talkVO.isCanDelete());
        assertTrue(talkVO.isCanEdit());
    }

    @Test
    @DisplayName("TalkVO - 计数属性默认值")
    void testTalkVO_DefaultCounts() {
        TalkVO talkVO = new TalkVO();

        assertEquals(0, talkVO.getViewCount().intValue(), "默认浏览数为0");
        assertEquals(0, talkVO.getLikeCount().intValue(), "默认点赞数为0");
        assertEquals(0, talkVO.getCommentCount().intValue(), "默认评论数为0");
    }
}
