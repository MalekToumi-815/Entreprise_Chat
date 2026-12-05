package com.chat.user_service.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.chat.user_service.dto.CreateUserRequest;
import com.chat.user_service.dto.UpdateUserRequest;
import com.chat.user_service.dto.UserResponse;
import com.chat.user_service.exception.UserExceptionHandler;
import com.chat.user_service.exception.UserNotFoundException;
import com.chat.user_service.service.UserService;

@WebMvcTest(UserController.class)
@Import(UserExceptionHandler.class)
class UserControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private UserService userService;

	@Test
	void createsUser() throws Exception {
		UUID id = UUID.randomUUID();
		UserResponse user = new UserResponse(id, "alice", "alice@example.com");
		when(userService.createUser(new CreateUserRequest("alice", "alice@example.com", "password123")))
				.thenReturn(user);

		mockMvc.perform(post("/api/users")
				.header("X-Internal-Secret", "b656adf412a34c2dfbf5d6e25ae67bf3ceea05d15b2c0b46ac94bf88fc7c555b")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"nickname":"alice","mail":"alice@example.com","password":"password123"}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(id.toString()))
				.andExpect(jsonPath("$.nickname").value("alice"))
				.andExpect(jsonPath("$.mail").value("alice@example.com"));
	}

	@Test
	void fetchesUserById() throws Exception {
		UUID id = UUID.randomUUID();
		when(userService.getUser(id)).thenReturn(new UserResponse(id, "alice", "alice@example.com"));

		mockMvc.perform(get("/api/users/{id}", id)
				.header("X-Internal-Secret", "b656adf412a34c2dfbf5d6e25ae67bf3ceea05d15b2c0b46ac94bf88fc7c555b"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id.toString()))
				.andExpect(jsonPath("$.nickname").value("alice"));
	}

	@Test
	void fetchesUserByNickname() throws Exception {
		UUID id = UUID.randomUUID();
		when(userService.getUserByNickname("alice"))
				.thenReturn(new UserResponse(id, "alice", "alice@example.com"));

		mockMvc.perform(get("/api/users/by-nickname/{nickname}", "alice")
				.header("X-Internal-Secret", "b656adf412a34c2dfbf5d6e25ae67bf3ceea05d15b2c0b46ac94bf88fc7c555b"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id.toString()))
				.andExpect(jsonPath("$.mail").value("alice@example.com"));
	}

	@Test
	void searchesUsersWithFiltersAndPagination() throws Exception {
		UUID id = UUID.randomUUID();
		UserResponse user = new UserResponse(id, "alice", "alice@example.com");
		PageRequest pageable = PageRequest.of(1, 2, Sort.by(Sort.Direction.ASC, "nickname"));
		when(userService.searchUsers(eq("ali"), eq("example.com"), eq(pageable)))
				.thenReturn(new PageImpl<>(List.of(user), pageable, 3));

		mockMvc.perform(get("/api/users")
				.header("X-Internal-Secret", "b656adf412a34c2dfbf5d6e25ae67bf3ceea05d15b2c0b46ac94bf88fc7c555b")
				.param("nickname", "ali")
				.param("mail", "example.com")
				.param("page", "1")
				.param("size", "2")
				.param("sort", "nickname,asc"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value(id.toString()))
				.andExpect(jsonPath("$.number").value(1))
				.andExpect(jsonPath("$.size").value(2));
	}

	@Test
	void updatesUser() throws Exception {
		UUID id = UUID.randomUUID();
		UserResponse user = new UserResponse(id, "alice-updated", "alice@example.com");
		when(userService.updateUser(
				eq(id),
				eq(new UpdateUserRequest("alice-updated", "alice@example.com", null, null))))
				.thenReturn(user);

		mockMvc.perform(put("/api/users/{id}", id)
				.header("X-Internal-Secret", "b656adf412a34c2dfbf5d6e25ae67bf3ceea05d15b2c0b46ac94bf88fc7c555b")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"nickname":"alice-updated","mail":"alice@example.com"}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id.toString()))
				.andExpect(jsonPath("$.nickname").value("alice-updated"));
	}

	@Test
	void rejectsInvalidCreateRequestBeforeCallingService() throws Exception {
		mockMvc.perform(post("/api/users")
				.header("X-Internal-Secret", "b656adf412a34c2dfbf5d6e25ae67bf3ceea05d15b2c0b46ac94bf88fc7c555b")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"nickname":" ","mail":"not-an-email","password":"short"}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

		verifyNoInteractions(userService);
	}

	@Test
	void mapsMissingUserToNotFoundResponse() throws Exception {
		UUID id = UUID.randomUUID();
		when(userService.getUser(id)).thenThrow(new UserNotFoundException());

		mockMvc.perform(get("/api/users/{id}", id)
				.header("X-Internal-Secret", "b656adf412a34c2dfbf5d6e25ae67bf3ceea05d15b2c0b46ac94bf88fc7c555b"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));

		verify(userService).getUser(id);
	}
}
