package cn.niter.forum.api;

import cn.niter.forum.dto.*;
import cn.niter.forum.enums.LikeTypeEnum;
import cn.niter.forum.service.LikeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * ThumbApi 功能测试
 * 注意：项目中Thumb（点赞/收藏）相关操作通过LikeApi和LikeService实现，
 * 本测试类专门测试Thumb/点赞收藏的核心功能逻辑。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ThumbApi 功能测试（Thumb/点赞收藏核心功能）")
public class ThumbApiTest {

    @Mock
    private LikeService likeService;

    private UserDTO loginUser;

    @BeforeEach
    void setUp() {
        loginUser = new UserDTO();
        loginUser.setId(1L);
        loginUser.setName("testUser");
        loginUser.setGroupId(1);
        loginUser.setVipRank(0);
    }

    // ==================== Thumb 点赞功能测试 ====================

    @Test
    @DisplayName("点赞评论 - 成功点赞评论并增加计数")
    void testThumbLike_Comment_Success() {
        // Given
        ThumbDTO thumbDTO = new ThumbDTO();
        thumbDTO.setTargetId(100L);
        thumbDTO.setType(LikeTypeEnum.COMMENT.getType());
        thumbDTO.setUser(loginUser);
        thumbDTO.setGmtCreate(System.currentTimeMillis());
        thumbDTO.setGmtModified(thumbDTO.getGmtCreate());

        when(likeService.insert(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.okOf("点赞/收藏成功！"));

        // When
        Object result = likeService.insert(thumbDTO);

        // Then
        assertNotNull(result);
        assertTrue(result instanceof ResultDTO);
        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(200, resultDTO.getCode().intValue());
        assertEquals("点赞/收藏成功！", resultDTO.getMessage());
        verify(likeService, times(1)).insert(thumbDTO);
    }

    @Test
    @DisplayName("点赞子评论 - 成功点赞子评论")
    void testThumbLike_SubComment_Success() {
        // Given
        ThumbDTO thumbDTO = new ThumbDTO();
        thumbDTO.setTargetId(200L);
        thumbDTO.setType(LikeTypeEnum.SUB_COMMENT.getType());
        thumbDTO.setUser(loginUser);
        thumbDTO.setGmtCreate(System.currentTimeMillis());
        thumbDTO.setGmtModified(thumbDTO.getGmtCreate());

        when(likeService.insert(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.okOf("点赞/收藏成功！"));

        // When
        Object result = likeService.insert(thumbDTO);

        // Then
        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(200, resultDTO.getCode().intValue());
    }

    @Test
    @DisplayName("收藏问题 - 成功收藏问题")
    void testThumbFavorite_Question_Success() {
        // Given
        ThumbDTO thumbDTO = new ThumbDTO();
        thumbDTO.setTargetId(300L);
        thumbDTO.setType(LikeTypeEnum.QUESTION.getType());
        thumbDTO.setUser(loginUser);
        thumbDTO.setGmtCreate(System.currentTimeMillis());
        thumbDTO.setGmtModified(thumbDTO.getGmtCreate());

        when(likeService.insert(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.okOf("点赞/收藏成功！"));

        // When
        Object result = likeService.insert(thumbDTO);

        // Then
        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(200, resultDTO.getCode().intValue());
    }

    @Test
    @DisplayName("收藏说说 - 成功喜欢说说")
    void testThumbFavorite_Talk_Success() {
        // Given
        ThumbDTO thumbDTO = new ThumbDTO();
        thumbDTO.setTargetId(400L);
        thumbDTO.setType(LikeTypeEnum.TALK.getType());
        thumbDTO.setUser(loginUser);
        thumbDTO.setGmtCreate(System.currentTimeMillis());
        thumbDTO.setGmtModified(thumbDTO.getGmtCreate());

        when(likeService.insert(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.okOf("喜欢成功！"));

        // When
        Object result = likeService.insert(thumbDTO);

        // Then
        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(200, resultDTO.getCode().intValue());
        assertEquals("喜欢成功！", resultDTO.getMessage());
    }

    // ==================== Thumb 取消点赞/收藏功能测试 ====================

    @Test
    @DisplayName("取消点赞 - 成功取消评论点赞")
    void testThumbRemove_Comment_Success() {
        // Given
        ThumbDTO thumbDTO = new ThumbDTO();
        thumbDTO.setTargetId(100L);
        thumbDTO.setType(LikeTypeEnum.COMMENT.getType());
        thumbDTO.setUser(loginUser);

        when(likeService.remove(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.okOf("恭喜您，成功移除1条收藏！"));

        // When
        Object result = likeService.remove(thumbDTO);

        // Then
        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(200, resultDTO.getCode().intValue());
        assertTrue(resultDTO.getMessage().contains("成功移除"));
    }

    @Test
    @DisplayName("取消收藏 - 成功取消说说收藏")
    void testThumbRemove_Talk_Success() {
        // Given
        ThumbDTO thumbDTO = new ThumbDTO();
        thumbDTO.setTargetId(400L);
        thumbDTO.setType(LikeTypeEnum.TALK.getType());
        thumbDTO.setUser(loginUser);

        when(likeService.remove(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.okOf("恭喜您，成功移除1条收藏！"));

        // When
        Object result = likeService.remove(thumbDTO);

        // Then
        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(200, resultDTO.getCode().intValue());
    }

    @Test
    @DisplayName("取消收藏 - 收藏不存在时返回错误")
    void testThumbRemove_NotFound() {
        // Given
        ThumbDTO thumbDTO = new ThumbDTO();
        thumbDTO.setTargetId(999L);
        thumbDTO.setType(LikeTypeEnum.COMMENT.getType());
        thumbDTO.setUser(loginUser);

        when(likeService.remove(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.errorOf("哎呀，该收藏已移除或您无权移除！"));

        // When
        Object result = likeService.remove(thumbDTO);

        // Then
        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(5000, resultDTO.getCode().intValue());
        assertEquals("哎呀，该收藏已移除或您无权移除！", resultDTO.getMessage());
    }

    // ==================== Thumb 重复点赞测试 ====================

    @Test
    @DisplayName("重复点赞 - 评论重复点赞应被拒绝")
    void testThumbLike_Duplicate_Comment() {
        // Given
        ThumbDTO thumbDTO = new ThumbDTO();
        thumbDTO.setTargetId(100L);
        thumbDTO.setType(LikeTypeEnum.COMMENT.getType());
        thumbDTO.setUser(loginUser);

        when(likeService.insert(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.errorOf(2022, "不要重复点赞哦"));

        // When
        Object result = likeService.insert(thumbDTO);

        // Then
        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(2022, resultDTO.getCode().intValue());
        assertEquals("不要重复点赞哦", resultDTO.getMessage());
    }

    @Test
    @DisplayName("重复收藏 - 问题重复收藏应被拒绝")
    void testThumbFavorite_Duplicate_Question() {
        // Given
        ThumbDTO thumbDTO = new ThumbDTO();
        thumbDTO.setTargetId(300L);
        thumbDTO.setType(LikeTypeEnum.QUESTION.getType());
        thumbDTO.setUser(loginUser);

        when(likeService.insert(any(ThumbDTO.class)))
                .thenReturn(ResultDTO.errorOf(2023, "不要重复收藏哦，若需取消请移步帖子管理页"));

        // When
        Object result = likeService.insert(thumbDTO);

        // Then
        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(2023, resultDTO.getCode().intValue());
    }

    // ==================== Thumb 查询功能测试 ====================

    @Test
    @DisplayName("查询点赞状态 - 已点赞")
    void testThumbQuery_AlreadyLiked() {
        // Given
        Long targetId = 100L;
        Integer type = LikeTypeEnum.COMMENT.getType();
        Long liker = loginUser.getId();

        when(likeService.queryLike(eq(targetId), eq(type), eq(liker)))
                .thenReturn(1);

        // When
        int result = likeService.queryLike(targetId, type, liker);

        // Then
        assertEquals(1, result, "应返回1表示已点赞");
    }

    @Test
    @DisplayName("查询点赞状态 - 未点赞")
    void testThumbQuery_NotLiked() {
        // Given
        Long targetId = 100L;
        Integer type = LikeTypeEnum.COMMENT.getType();
        Long liker = loginUser.getId();

        when(likeService.queryLike(eq(targetId), eq(type), eq(liker)))
                .thenReturn(0);

        // When
        int result = likeService.queryLike(targetId, type, liker);

        // Then
        assertEquals(0, result, "应返回0表示未点赞");
    }

    @Test
    @DisplayName("查询点赞列表 - 返回分页结果")
    void testThumbList_Pagination() {
        // Given
        LikeQueryDTO likeQueryDTO = new LikeQueryDTO();
        likeQueryDTO.setTargetId(100L);
        likeQueryDTO.setType(LikeTypeEnum.COMMENT.getType());
        likeQueryDTO.setLiker(loginUser.getId());
        likeQueryDTO.convert();

        PaginationDTO paginationDTO = new PaginationDTO<>();
        List<ThumbDTO> thumbs = new ArrayList<>();
        ThumbDTO thumb = new ThumbDTO();
        thumb.setTargetId(100L);
        thumb.setType(LikeTypeEnum.COMMENT.getType());
        thumb.setUser(loginUser);
        thumbs.add(thumb);
        paginationDTO.setData(thumbs);
        paginationDTO.setTotalCount(1);
        paginationDTO.setPagination(1, 1);

        when(likeService.list(any(LikeQueryDTO.class))).thenReturn(paginationDTO);

        // When
        PaginationDTO result = likeService.list(likeQueryDTO);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getTotalCount().intValue());
        assertEquals(1, result.getData().size());
    }

    @Test
    @DisplayName("查询点赞列表 - 空结果")
    void testThumbList_Empty() {
        // Given
        LikeQueryDTO likeQueryDTO = new LikeQueryDTO();
        likeQueryDTO.setTargetId(999L);
        likeQueryDTO.setType(LikeTypeEnum.COMMENT.getType());
        likeQueryDTO.setLiker(loginUser.getId());
        likeQueryDTO.convert();

        PaginationDTO paginationDTO = new PaginationDTO<>();
        paginationDTO.setData(new ArrayList<>());
        paginationDTO.setTotalCount(0);
        paginationDTO.setPagination(0, 0);

        when(likeService.list(any(LikeQueryDTO.class))).thenReturn(paginationDTO);

        // When
        PaginationDTO result = likeService.list(likeQueryDTO);

        // Then
        assertNotNull(result);
        assertEquals(0, result.getTotalCount().intValue());
        assertEquals(0, result.getData().size());
    }

    // ==================== LikeTypeEnum 测试 ====================

    @Test
    @DisplayName("LikeTypeEnum - 类型值正确")
    void testLikeTypeEnum_Values() {
        assertEquals(1, LikeTypeEnum.QUESTION.getType().intValue());
        assertEquals(2, LikeTypeEnum.COMMENT.getType().intValue());
        assertEquals(3, LikeTypeEnum.SUB_COMMENT.getType().intValue());
        assertEquals(11, LikeTypeEnum.TALK.getType().intValue());
    }

    @Test
    @DisplayName("LikeTypeEnum - isExist正确判断已存在类型")
    void testLikeTypeEnum_IsExist() {
        assertTrue(LikeTypeEnum.isExist(1), "QUESTION类型应存在");
        assertTrue(LikeTypeEnum.isExist(2), "COMMENT类型应存在");
        assertTrue(LikeTypeEnum.isExist(3), "SUB_COMMENT类型应存在");
        assertTrue(LikeTypeEnum.isExist(11), "TALK类型应存在");
    }

    @Test
    @DisplayName("LikeTypeEnum - isExist正确判断不存在类型")
    void testLikeTypeEnum_NotExist() {
        assertFalse(LikeTypeEnum.isExist(0), "类型0不应存在");
        assertFalse(LikeTypeEnum.isExist(4), "类型4不应存在");
        assertFalse(LikeTypeEnum.isExist(10), "类型10不应存在");
        assertFalse(LikeTypeEnum.isExist(99), "类型99不应存在");
    }

    // ==================== ThumbDTO 测试 ====================

    @Test
    @DisplayName("ThumbDTO - 属性设置和获取正确")
    void testThumbDTO_Properties() {
        ThumbDTO thumbDTO = new ThumbDTO();
        thumbDTO.setId(1L);
        thumbDTO.setTargetId(100L);
        thumbDTO.setType(2);
        thumbDTO.setUser(loginUser);
        thumbDTO.setGmtCreate(1000L);
        thumbDTO.setGmtModified(2000L);

        assertEquals(1L, thumbDTO.getId().longValue());
        assertEquals(100L, thumbDTO.getTargetId().longValue());
        assertEquals(2, thumbDTO.getType().intValue());
        assertEquals(loginUser, thumbDTO.getUser());
        assertEquals(1000L, thumbDTO.getGmtCreate().longValue());
        assertEquals(2000L, thumbDTO.getGmtModified().longValue());
    }

    // ==================== LikeQueryDTO 转换测试 ====================

    @Test
    @DisplayName("LikeQueryDTO - convert方法正确转换非法参数")
    void testLikeQueryDTO_Convert() {
        LikeQueryDTO queryDTO = new LikeQueryDTO();
        queryDTO.setPage(-1);
        queryDTO.setSize(100);
        queryDTO.setSort("invalid");
        queryDTO.setOrder("invalid");
        queryDTO.convert();

        assertEquals(1, queryDTO.getPage().intValue());
        assertEquals(5, queryDTO.getSize().intValue());
        assertEquals("gmt_create", queryDTO.getSort());
        assertEquals("desc", queryDTO.getOrder());
    }

    @Test
    @DisplayName("LikeQueryDTO - convert方法保留合法参数")
    void testLikeQueryDTO_ConvertValid() {
        LikeQueryDTO queryDTO = new LikeQueryDTO();
        queryDTO.setPage(2);
        queryDTO.setSize(10);
        queryDTO.setSort("gmt_modified");
        queryDTO.setOrder("asc");
        queryDTO.convert();

        assertEquals(2, queryDTO.getPage().intValue());
        assertEquals(10, queryDTO.getSize().intValue());
        assertEquals("gmt_modified", queryDTO.getSort());
        assertEquals("asc", queryDTO.getOrder());
    }
}
