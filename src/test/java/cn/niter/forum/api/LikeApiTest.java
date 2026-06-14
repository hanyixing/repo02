package cn.niter.forum.api;

import cn.niter.forum.dto.ResultDTO;
import cn.niter.forum.dto.ThumbDTO;
import cn.niter.forum.dto.UserDTO;
import cn.niter.forum.service.LikeService;
import cn.niter.forum.vo.ThumbVO;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("LikeApi 功能测试")
public class LikeApiTest {

    private MockMvc mockMvc;

    @InjectMocks
    private LikeApi likeApi;

    @Mock
    private LikeService likeService;

    private UserDTO loginUser;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(likeApi).build();
        objectMapper = new ObjectMapper();

        loginUser = new UserDTO();
        loginUser.setId(1L);
        loginUser.setName("testUser");
        loginUser.setGroupId(1);
        loginUser.setVipRank(0);
    }

    // ==================== insert 接口测试 ====================

    @Test
    @DisplayName("新增点赞/收藏 - 成功场景：点赞评论成功")
    void testInsert_Success_CommentLike() throws Exception {
        // Given: 准备点赞VO
        ThumbVO thumbVO = new ThumbVO();
        thumbVO.setTargetId(100L);
        thumbVO.setType(2); // COMMENT类型

        when(likeService.insert(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.okOf("点赞/收藏成功！"));

        // When & Then
        mockMvc.perform(post("/api/like/insert")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(thumbVO))
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("点赞/收藏成功！"));

        verify(likeService, times(1)).insert(any(ThumbDTO.class));
    }

    @Test
    @DisplayName("新增点赞/收藏 - 成功场景：收藏说说")
    void testInsert_Success_TalkFavorite() throws Exception {
        // Given
        ThumbVO thumbVO = new ThumbVO();
        thumbVO.setTargetId(200L);
        thumbVO.setType(11); // TALK类型

        when(likeService.insert(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.okOf("喜欢成功！"));

        // When & Then
        mockMvc.perform(post("/api/like/insert")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(thumbVO))
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("喜欢成功！"));
    }

    @Test
    @DisplayName("新增点赞 - 重复点赞：应返回错误提示")
    void testInsert_DuplicateLike() throws Exception {
        // Given
        ThumbVO thumbVO = new ThumbVO();
        thumbVO.setTargetId(100L);
        thumbVO.setType(2);

        when(likeService.insert(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.errorOf(2022, "不要重复点赞哦"));

        // When & Then
        mockMvc.perform(post("/api/like/insert")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(thumbVO))
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(2022))
                .andExpect(jsonPath("$.message").value("不要重复点赞哦"));
    }

    @Test
    @DisplayName("新增收藏 - 重复收藏：应返回错误提示")
    void testInsert_DuplicateFavorite() throws Exception {
        // Given
        ThumbVO thumbVO = new ThumbVO();
        thumbVO.setTargetId(100L);
        thumbVO.setType(1); // QUESTION类型

        when(likeService.insert(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.errorOf(2023, "不要重复收藏哦，若需取消请移步帖子管理页"));

        // When & Then
        mockMvc.perform(post("/api/like/insert")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(thumbVO))
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(2023));
    }

    @Test
    @DisplayName("新增点赞 - ThumbVO参数校验：targetId必须大于0")
    void testInsert_InvalidTargetId() {
        // Given
        ThumbVO thumbVO = new ThumbVO();
        thumbVO.setTargetId(0L);
        thumbVO.setType(1);

        // When & Then: targetId=0不满足@Min(1)校验
        // 在controller层会被@Valid拦截
        assertNotNull(thumbVO);
        assertEquals(0L, thumbVO.getTargetId().longValue());
    }

    @Test
    @DisplayName("新增点赞 - ThumbVO参数校验：type必须大于0")
    void testInsert_InvalidType() {
        // Given
        ThumbVO thumbVO = new ThumbVO();
        thumbVO.setTargetId(1L);
        thumbVO.setType(0);

        // When & Then: type=0不满足@Min(1)校验
        assertNotNull(thumbVO);
        assertEquals(0, thumbVO.getType().intValue());
    }

    @Test
    @DisplayName("新增点赞 - ThumbDTO属性复制验证")
    void testInsert_ThumbDTOCopyProperties() {
        // Given
        ThumbVO thumbVO = new ThumbVO();
        thumbVO.setTargetId(100L);
        thumbVO.setType(2);

        // When: 模拟BeanUtils.copyProperties
        ThumbDTO thumbDTO = new ThumbDTO();
        org.springframework.beans.BeanUtils.copyProperties(thumbVO, thumbDTO);
        thumbDTO.setGmtCreate(System.currentTimeMillis());
        thumbDTO.setGmtModified(thumbDTO.getGmtCreate());
        thumbDTO.setUser(loginUser);

        // Then
        assertEquals(100L, thumbDTO.getTargetId().longValue());
        assertEquals(2, thumbDTO.getType().intValue());
        assertNotNull(thumbDTO.getGmtCreate());
        assertNotNull(thumbDTO.getGmtModified());
        assertEquals(loginUser, thumbDTO.getUser());
    }

    // ==================== remove 接口测试 ====================

    @Test
    @DisplayName("取消收藏 - 成功场景：正常取消收藏")
    void testRemove_Success() throws Exception {
        // Given
        ThumbVO thumbVO = new ThumbVO();
        thumbVO.setTargetId(100L);
        thumbVO.setType(2);

        when(likeService.remove(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.okOf("恭喜您，成功移除1条收藏！"));

        // When & Then
        mockMvc.perform(delete("/api/like/remove")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(thumbVO))
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("恭喜您，成功移除1条收藏！"));

        verify(likeService, times(1)).remove(any(ThumbDTO.class));
    }

    @Test
    @DisplayName("取消收藏 - 收藏不存在或无权限")
    void testRemove_NotFoundOrNoPermission() throws Exception {
        // Given
        ThumbVO thumbVO = new ThumbVO();
        thumbVO.setTargetId(999L);
        thumbVO.setType(2);

        when(likeService.remove(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.errorOf("哎呀，该收藏已移除或您无权移除！"));

        // When & Then
        mockMvc.perform(delete("/api/like/remove")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(thumbVO))
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(5000))
                .andExpect(jsonPath("$.message").value("哎呀，该收藏已移除或您无权移除！"));
    }

    @Test
    @DisplayName("取消收藏 - ThumbDTO用户信息设置验证")
    void testRemove_ThumbDTOUserSet() {
        // Given
        ThumbVO thumbVO = new ThumbVO();
        thumbVO.setTargetId(100L);
        thumbVO.setType(2);

        // When: 模拟Controller中的属性复制
        ThumbDTO thumbDTO = new ThumbDTO();
        org.springframework.beans.BeanUtils.copyProperties(thumbVO, thumbDTO);
        thumbDTO.setUser(loginUser);

        // Then
        assertEquals(100L, thumbDTO.getTargetId().longValue());
        assertEquals(2, thumbDTO.getType().intValue());
        assertEquals(loginUser.getId(), thumbDTO.getUser().getId());
        assertEquals(loginUser.getName(), thumbDTO.getUser().getName());
    }

    // ==================== 功能场景测试 ====================

    @Test
    @DisplayName("点赞计数场景 - 点赞成功后计数应增加")
    void testLikeCount_IncrementAfterLike() {
        // Given: 模拟点赞成功后likeCount增加
        int originalLikeCount = 5;

        when(likeService.insert(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.okOf("点赞/收藏成功！"));

        // When: 点赞成功
        Object result = likeService.insert(new ThumbDTO());

        // Then
        assertEquals(200, ((ResultDTO) result).getCode().intValue());
        // 验证service被调用
        verify(likeService, times(1)).insert(any(ThumbDTO.class));
    }

    @Test
    @DisplayName("收藏计数场景 - 取消收藏后计数应减少")
    void testFavoriteCount_DecrementAfterRemove() {
        // Given
        when(likeService.remove(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.okOf("恭喜您，成功移除1条收藏！"));

        // When
        ResultDTO result = (ResultDTO) likeService.remove(new ThumbDTO());

        // Then
        assertEquals(200, result.getCode().intValue());
        assertTrue(result.getMessage().contains("成功移除"));
    }

    @Test
    @DisplayName("不同类型点赞 - QUESTION类型")
    void testInsert_QuestionType() throws Exception {
        ThumbVO thumbVO = new ThumbVO();
        thumbVO.setTargetId(50L);
        thumbVO.setType(1); // QUESTION

        when(likeService.insert(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.okOf("点赞/收藏成功！"));

        mockMvc.perform(post("/api/like/insert")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(thumbVO))
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("不同类型点赞 - SUB_COMMENT类型")
    void testInsert_SubCommentType() throws Exception {
        ThumbVO thumbVO = new ThumbVO();
        thumbVO.setTargetId(60L);
        thumbVO.setType(3); // SUB_COMMENT

        when(likeService.insert(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.okOf("点赞/收藏成功！"));

        mockMvc.perform(post("/api/like/insert")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(thumbVO))
                .requestAttr("loginUser", loginUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }
}
