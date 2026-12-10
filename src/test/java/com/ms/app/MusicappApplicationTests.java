package com.ms.app;

import com.ms.app.Security.JwtService;
import com.ms.app.model.User;
import com.ms.app.repository.ArtistRepository;
import com.ms.app.repository.UserRoleRepository;
import com.ms.app.repository.UsersRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MusicappApplicationTests {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private UsersRepository usersRepository;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private UserRoleRepository userRoleRepository;

	@Autowired
	private ArtistRepository artistRepository;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void contextLoads() {
	}

	@Test
	void createsEveryTableFromTheErd() {
		List<String> expectedTables = List.of(
				"users", "artists", "genres", "tags", "songs", "song_genres", "song_tags",
				"song_artists", "playlists", "playlist_songs", "history", "song_daily_stats",
				"user_likes", "comments", "follows", "notifications", "reports", "roles",
				"permissions", "role_permissions", "user_roles", "artist_requests", "refresh_tokens",
				"verification_tokens", "login_attempts", "audit_logs");
		String placeholders = String.join(",", java.util.Collections.nCopies(expectedTables.size(), "?"));
		Integer existingTables = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM information_schema.tables "
						+ "WHERE table_schema = current_schema() AND table_name IN (" + placeholders + ")",
				Integer.class,
				expectedTables.toArray());

		Assertions.assertEquals(expectedTables.size(), existingTables);
	}

	@Test
	void seedsUserAndAdminAccountsWithTheirRoles() {
		Integer seededAccounts = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM users u "
						+ "JOIN user_roles ur ON ur.user_id = u.id "
						+ "JOIN roles r ON r.id = ur.role_id "
						+ "WHERE (u.username = 'demo' AND r.name = 'USER') "
						+ "OR (u.username = 'admin' AND r.name = 'ADMIN')",
				Integer.class);

		Assertions.assertEquals(2, seededAccounts);
	}

	@Test
	@Transactional
	void onlyAdminsCanCreateArtists() throws Exception {
		User user = usersRepository.findByUsername("demo").orElseThrow();
		String token = jwtService.generateToken(user.getUsername(), user.getId());

		mockMvc.perform(post("/api/artists")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Blocked artist\"}"))
				.andExpect(status().isForbidden());

		User admin = usersRepository.findByUsername("admin").orElseThrow();
		String adminToken = jwtService.generateToken(admin.getUsername(), admin.getId());

		mockMvc.perform(post("/api/artists")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Managed artist\"}"))
				.andExpect(status().isOk());
	}

	@Test
	void exposesCurrentUserRolesToTheFrontend() throws Exception {
		User admin = usersRepository.findByUsername("admin").orElseThrow();
		String token = jwtService.generateToken(admin.getUsername(), admin.getId());

		mockMvc.perform(get("/api/user/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.roles", hasItem("ADMIN")));
	}

	@Test
	@Transactional
	void onlyAdminsCanListAndInspectUsers() throws Exception {
		User user = usersRepository.findByUsername("demo").orElseThrow();
		String userToken = jwtService.generateToken(user.getUsername(), user.getId());
		mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + userToken))
				.andExpect(status().isForbidden());

		User admin = usersRepository.findByUsername("admin").orElseThrow();
		String adminToken = jwtService.generateToken(admin.getUsername(), admin.getId());
		mockMvc.perform(get("/api/admin/users")
						.param("page", "0")
						.param("sort", "name")
						.param("direction", "asc")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.size").value(10))
				.andExpect(jsonPath("$.content").isArray());
		mockMvc.perform(get("/api/admin/users")
						.param("role", "USER")
						.param("query", "demo")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[*].id", hasItem(user.getId().intValue())));

		mockMvc.perform(get("/api/admin/users/" + user.getId())
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(user.getEmail()))
				.andExpect(jsonPath("$.roles", hasItem("USER")));
	}

	@Test
	@Transactional
	void artistRequestCanBeSubmittedAndApprovedOnlyOnce() throws Exception {
		User user = usersRepository.findByUsername("demo").orElseThrow();
		String userToken = jwtService.generateToken(user.getUsername(), user.getId());
		String response = mockMvc.perform(post("/api/artist-requests")
						.header("Authorization", "Bearer " + userToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Integration Artist\",\"bio\":\"Artist bio\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andReturn().getResponse().getContentAsString();
		JsonNode request = objectMapper.readTree(response);
		long requestId = request.get("id").asLong();

		User admin = usersRepository.findByUsername("admin").orElseThrow();
		String adminToken = jwtService.generateToken(admin.getUsername(), admin.getId());
		mockMvc.perform(post("/api/admin/artist-requests/" + requestId + "/approve")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("APPROVED"));
		mockMvc.perform(post("/api/admin/artist-requests/" + requestId + "/approve")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isConflict());

		Assertions.assertTrue(userRoleRepository.findRoleNamesByUserId(user.getId()).contains("ARTIST"));
		Assertions.assertTrue(artistRepository.findFirstByUserIdOrderByIdAsc(user.getId()).isPresent());
	}
}
