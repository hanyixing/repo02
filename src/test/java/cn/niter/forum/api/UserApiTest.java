package cn.niter.forum.api;

import cn.niter.forum.dto.PaginationDTO;
import cn.niter.forum.dto.ResultDTO;
import cn.niter.forum.dto.UserQueryDTO;
import cn.niter.forum.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link UserApi} 单元测试。
 * <p>使用 Mockito 隔离 {@code UserService}，验证查询条件的构建/归一化以及结果包装，不加载 Spring 上下文。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("UserApi 单元测试")
class UserApiTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private UserApi userApi;

    @Test
    @DisplayName("查询用户：构建查询条件并包装分页结果")
    void list_delegatesAndWraps() {
        PaginationDTO pagination = new PaginationDTO();
        when(userService.list(any(UserQueryDTO.class))).thenReturn(pagination);

        Object result = userApi.commentList(1L, "alice", "a@b.com", "13800000000", 1, 10, "gmt_create", "desc");

        assertTrue(result instanceof ResultDTO);
        ResultDTO resultDTO = (ResultDTO) result;
        assertEquals(200, resultDTO.getCode().intValue());
        assertSame(pagination, resultDTO.getData());

        ArgumentCaptor<UserQueryDTO> captor = ArgumentCaptor.forClass(UserQueryDTO.class);
        verify(userService).list(captor.capture());
        UserQueryDTO query = captor.getValue();
        assertEquals(1L, query.getId().longValue());
        assertEquals("alice", query.getName());
        assertEquals("a@b.com", query.getEmail());
        assertEquals("13800000000", query.getPhone());
    }

    @Test
    @DisplayName("查询用户：非法分页参数被 convert() 归一化")
    void list_normalizesInvalidPaging() {
        when(userService.list(any(UserQueryDTO.class))).thenReturn(new PaginationDTO());

        // page=0 与 size=999 为非法值，convert() 应分别归一化为 1 与 5；非法排序字段归一化为默认值
        userApi.commentList(null, null, null, null, 0, 999, "illegal_sort", "illegal_order");

        ArgumentCaptor<UserQueryDTO> captor = ArgumentCaptor.forClass(UserQueryDTO.class);
        verify(userService).list(captor.capture());
        UserQueryDTO query = captor.getValue();
        assertEquals(1, query.getPage().intValue());
        assertEquals(5, query.getSize().intValue());
        assertEquals("gmt_create", query.getSort());
        assertEquals("desc", query.getOrder());
    }
}
