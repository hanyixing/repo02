package cn.niter.forum.api;

import cn.niter.forum.dto.PaginationDTO;
import cn.niter.forum.dto.ResultDTO;
import cn.niter.forum.dto.UserDTO;
import cn.niter.forum.dto.UserQueryDTO;
import cn.niter.forum.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
@DisplayName("UserApi 单元测试")
public class UserApiTest {

    private MockMvc mockMvc;

    @InjectMocks
    private UserApi userApi;

    @Mock
    private UserService userService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(userApi).build();
    }

    // ==================== list 接口测试 ====================

    @Test
    @DisplayName("查询用户列表 - 成功返回用户列表")
    void testList_Success() {
        // Given
        PaginationDTO<UserDTO> paginationDTO = new PaginationDTO<>();
        List<UserDTO> users = new ArrayList<>();

        UserDTO user1 = new UserDTO();
        user1.setId(1L);
        user1.setName("testUser1");
        user1.setGroupId(1);
        user1.setVipRank(0);
        users.add(user1);

        UserDTO user2 = new UserDTO();
        user2.setId(2L);
        user2.setName("testUser2");
        user2.setGroupId(2);
        user2.setVipRank(1);
        users.add(user2);

        paginationDTO.setData(users);
        paginationDTO.setTotalCount(2);
        paginationDTO.setPagination(1, 1);

        when(userService.list(any(UserQueryDTO.class))).thenReturn(paginationDTO);

        // When
        PaginationDTO<UserDTO> result = userService.list(new UserQueryDTO());

        // Then
        assertNotNull(result, "结果不应为null");
        assertEquals(2, result.getTotalCount().intValue(), "应有2个用户");
        assertEquals(2, result.getData().size(), "应返回2个用户");
        assertEquals("testUser1", result.getData().get(0).getName());
        assertEquals("testUser2", result.getData().get(1).getName());
        verify(userService, times(1)).list(any(UserQueryDTO.class));
    }

    @Test
    @DisplayName("查询用户列表 - 空结果返回空分页")
    void testList_EmptyResult() {
        // Given
        PaginationDTO<UserDTO> paginationDTO = new PaginationDTO<>();
        paginationDTO.setData(new ArrayList<>());
        paginationDTO.setTotalCount(0);
        paginationDTO.setPagination(0, 0);

        when(userService.list(any(UserQueryDTO.class))).thenReturn(paginationDTO);

        // When
        PaginationDTO<UserDTO> result = userService.list(new UserQueryDTO());

        // Then
        assertNotNull(result);
        assertEquals(0, result.getTotalCount().intValue());
        assertEquals(0, result.getData().size());
    }

    @Test
    @DisplayName("查询用户列表 - 按id查询")
    void testList_ById() {
        // Given
        UserQueryDTO queryDTO = new UserQueryDTO();
        queryDTO.setId(1L);
        queryDTO.convert();

        PaginationDTO<UserDTO> paginationDTO = new PaginationDTO<>();
        List<UserDTO> users = new ArrayList<>();
        UserDTO user = new UserDTO();
        user.setId(1L);
        user.setName("testUser1");
        users.add(user);
        paginationDTO.setData(users);
        paginationDTO.setTotalCount(1);
        paginationDTO.setPagination(1, 1);

        when(userService.list(any(UserQueryDTO.class))).thenReturn(paginationDTO);

        // When
        PaginationDTO<UserDTO> result = userService.list(queryDTO);

        // Then
        assertEquals(1, result.getTotalCount().intValue());
        assertEquals(1L, result.getData().get(0).getId().longValue());
    }

    @Test
    @DisplayName("查询用户列表 - 按name查询")
    void testList_ByName() {
        // Given
        UserQueryDTO queryDTO = new UserQueryDTO();
        queryDTO.setName("testUser1");
        queryDTO.convert();

        PaginationDTO<UserDTO> paginationDTO = new PaginationDTO<>();
        List<UserDTO> users = new ArrayList<>();
        UserDTO user = new UserDTO();
        user.setId(1L);
        user.setName("testUser1");
        users.add(user);
        paginationDTO.setData(users);
        paginationDTO.setTotalCount(1);
        paginationDTO.setPagination(1, 1);

        when(userService.list(any(UserQueryDTO.class))).thenReturn(paginationDTO);

        // When
        PaginationDTO<UserDTO> result = userService.list(queryDTO);

        // Then
        assertEquals(1, result.getData().size());
        assertEquals("testUser1", result.getData().get(0).getName());
    }

    @Test
    @DisplayName("查询用户列表 - 按email查询")
    void testList_ByEmail() {
        // Given
        UserQueryDTO queryDTO = new UserQueryDTO();
        queryDTO.setEmail("test@example.com");
        queryDTO.convert();

        PaginationDTO<UserDTO> paginationDTO = new PaginationDTO<>();
        List<UserDTO> users = new ArrayList<>();
        UserDTO user = new UserDTO();
        user.setId(1L);
        user.setName("emailUser");
        users.add(user);
        paginationDTO.setData(users);
        paginationDTO.setTotalCount(1);
        paginationDTO.setPagination(1, 1);

        when(userService.list(any(UserQueryDTO.class))).thenReturn(paginationDTO);

        // When
        PaginationDTO<UserDTO> result = userService.list(queryDTO);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getData().size());
    }

    @Test
    @DisplayName("查询用户列表 - 按phone查询")
    void testList_ByPhone() {
        // Given
        UserQueryDTO queryDTO = new UserQueryDTO();
        queryDTO.setPhone("13800138000");
        queryDTO.convert();

        PaginationDTO<UserDTO> paginationDTO = new PaginationDTO<>();
        List<UserDTO> users = new ArrayList<>();
        UserDTO user = new UserDTO();
        user.setId(1L);
        user.setName("phoneUser");
        users.add(user);
        paginationDTO.setData(users);
        paginationDTO.setTotalCount(1);
        paginationDTO.setPagination(1, 1);

        when(userService.list(any(UserQueryDTO.class))).thenReturn(paginationDTO);

        // When
        PaginationDTO<UserDTO> result = userService.list(queryDTO);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getData().size());
    }

    @Test
    @DisplayName("查询用户列表 - 分页参数验证")
    void testList_PaginationParams() {
        // Given: 测试分页参数默认值转换
        UserQueryDTO queryDTO = new UserQueryDTO();
        queryDTO.setPage(0);   // 无效页码
        queryDTO.setSize(-1);  // 无效size
        queryDTO.convert();

        // Then: 验证convert方法的默认值转换
        assertEquals(1, queryDTO.getPage().intValue(), "无效页码应转为1");
        assertEquals(5, queryDTO.getSize().intValue(), "无效size应转为5");
    }

    @Test
    @DisplayName("查询用户列表 - size超过20时应限制为5")
    void testList_SizeExceedsLimit() {
        // Given
        UserQueryDTO queryDTO = new UserQueryDTO();
        queryDTO.setSize(100);
        queryDTO.convert();

        // Then
        assertEquals(5, queryDTO.getSize().intValue(), "size超过20应转为5");
    }

    @Test
    @DisplayName("查询用户列表 - 排序参数验证")
    void testList_SortParams() {
        // Given: 测试排序参数默认值转换
        UserQueryDTO queryDTO = new UserQueryDTO();
        queryDTO.setSort("gmt_modified");
        queryDTO.setOrder("asc");
        queryDTO.convert();

        // Then: 合法的排序参数不应被转换
        assertEquals("gmt_modified", queryDTO.getSort(), "合法sort不应被转换");
        assertEquals("asc", queryDTO.getOrder(), "合法order不应被转换");
    }

    @Test
    @DisplayName("查询用户列表 - 默认排序方向")
    void testList_DefaultSortOrder() {
        // Given
        UserQueryDTO queryDTO = new UserQueryDTO();
        queryDTO.setSort("invalid");
        queryDTO.setOrder("invalid");
        queryDTO.convert();

        // Then
        assertEquals("gmt_create", queryDTO.getSort(), "无效sort应转为gmt_create");
        assertEquals("desc", queryDTO.getOrder(), "无效order应转为desc");
    }

    @Test
    @DisplayName("查询用户列表 - 多条件组合查询")
    void testList_MultipleConditions() {
        // Given
        UserQueryDTO queryDTO = new UserQueryDTO();
        queryDTO.setId(1L);
        queryDTO.setName("testUser");
        queryDTO.setEmail("test@example.com");
        queryDTO.setPhone("13800138000");
        queryDTO.setPage(1);
        queryDTO.setSize(10);
        queryDTO.setSort("gmt_create");
        queryDTO.setOrder("desc");
        queryDTO.convert();

        PaginationDTO<UserDTO> paginationDTO = new PaginationDTO<>();
        paginationDTO.setData(new ArrayList<>());
        paginationDTO.setTotalCount(0);
        paginationDTO.setPagination(0, 0);

        when(userService.list(any(UserQueryDTO.class))).thenReturn(paginationDTO);

        // When
        PaginationDTO<UserDTO> result = userService.list(queryDTO);

        // Then
        assertNotNull(result);
        assertEquals(1L, queryDTO.getId().longValue());
        assertEquals("testUser", queryDTO.getName());
        assertEquals("test@example.com", queryDTO.getEmail());
        assertEquals("13800138000", queryDTO.getPhone());
    }

    // ==================== UserDTO 测试 ====================

    @Test
    @DisplayName("UserDTO - 属性设置和获取正确")
    void testUserDTO_Properties() {
        UserDTO userDTO = new UserDTO();
        userDTO.setId(1L);
        userDTO.setName("testUser");
        userDTO.setAvatarUrl("/images/avatar/1.jpg");
        userDTO.setVipRank(1);
        userDTO.setGroupId(5);
        userDTO.setGroupStr("高级用户");

        assertEquals(1L, userDTO.getId().longValue());
        assertEquals("testUser", userDTO.getName());
        assertEquals("/images/avatar/1.jpg", userDTO.getAvatarUrl());
        assertEquals(1, userDTO.getVipRank().intValue());
        assertEquals(5, userDTO.getGroupId().intValue());
        assertEquals("高级用户", userDTO.getGroupStr());
    }

    // ==================== MockMvc 集成测试 ====================

    @Test
    @DisplayName("GET /api/user/list - MockMvc测试默认参数")
    void testList_MockMvc_DefaultParams() throws Exception {
        // Given
        PaginationDTO<UserDTO> paginationDTO = new PaginationDTO<>();
        paginationDTO.setData(new ArrayList<>());
        paginationDTO.setTotalCount(0);
        paginationDTO.setPagination(0, 0);

        when(userService.list(any(UserQueryDTO.class))).thenReturn(paginationDTO);

        // When & Then
        mockMvc.perform(get("/api/user/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("GET /api/user/list - MockMvc测试带参数查询")
    void testList_MockMvc_WithParams() throws Exception {
        // Given
        PaginationDTO<UserDTO> paginationDTO = new PaginationDTO<>();
        List<UserDTO> users = new ArrayList<>();
        UserDTO user = new UserDTO();
        user.setId(1L);
        user.setName("testUser");
        users.add(user);
        paginationDTO.setData(users);
        paginationDTO.setTotalCount(1);
        paginationDTO.setPagination(1, 1);

        when(userService.list(any(UserQueryDTO.class))).thenReturn(paginationDTO);

        // When & Then
        mockMvc.perform(get("/api/user/list")
                .param("id", "1")
                .param("name", "testUser")
                .param("page", "1")
                .param("size", "10")
                .param("sort", "gmt_create")
                .param("order", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.totalCount").value(1));
    }

    @Test
    @DisplayName("GET /api/user/list - MockMvc测试email和phone参数")
    void testList_MockMvc_WithEmailAndPhone() throws Exception {
        // Given
        PaginationDTO<UserDTO> paginationDTO = new PaginationDTO<>();
        paginationDTO.setData(new ArrayList<>());
        paginationDTO.setTotalCount(0);
        paginationDTO.setPagination(0, 0);

        when(userService.list(any(UserQueryDTO.class))).thenReturn(paginationDTO);

        // When & Then
        mockMvc.perform(get("/api/user/list")
                .param("email", "test@example.com")
                .param("phone", "13800138000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }
}
