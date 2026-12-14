package com.ms.app;

import com.ms.app.Security.JwtService;
import com.ms.app.model.User;
import com.ms.app.service.CloudinaryService;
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
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.profiles.active=dev",
		"SEED_USER_PASSWORD=TestUserPassword123!",
		"SEED_ADMIN_PASSWORD=TestAdminPassword123!",
		"CLOUDINARY_CLOUD_NAME=test",
		"CLOUDINARY_API_KEY=test",
		"CLOUDINARY_API_SECRET=test",
		"JWT_SECRET=0123456789abcdef0123456789abcdef"
})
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

	@MockBean
	private CloudinaryService cloudinaryService;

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
				"verification_tokens", "login_attempts", "audit_logs", "admin_banners",
				"site_languages", "theme_colors", "notification_campaigns", "admin_media_images");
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
	void usersCannotReadAnotherUsersListeningHistory() throws Exception {
		User user = usersRepository.findByUsername("demo").orElseThrow();
		User admin = usersRepository.findByUsername("admin").orElseThrow();
		String token = jwtService.generateToken(user.getUsername(), user.getId());

		mockMvc.perform(get("/api/history/user/" + admin.getId())
						.header("Authorization", "Bearer " + token)
						.param("page", "0")
						.param("size", "10"))
				.andExpect(status().isForbidden());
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
	void onlyApprovedPublicSongsAreDiscoverableAndAdminsCanReviewAndResolveReports() throws Exception {
		User owner = usersRepository.findByUsername("demo").orElseThrow();
		User admin = usersRepository.findByUsername("admin").orElseThrow();
		String ownerToken = jwtService.generateToken(owner.getUsername(), owner.getId());
		String adminToken = jwtService.generateToken(admin.getUsername(), admin.getId());
		Long pendingId = insertSong(owner.getId(), "Pending song", "PENDING", true);
		Long privateId = insertSong(owner.getId(), "Private song", "ACTIVE", false);
		Long declineId = insertSong(owner.getId(), "Decline song", "PENDING", false);

		mockMvc.perform(get("/api/songs").header("Authorization", "Bearer " + ownerToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[*].id", not(hasItem(pendingId.intValue()))))
				.andExpect(jsonPath("$.content[*].id", not(hasItem(privateId.intValue()))));
		mockMvc.perform(get("/api/songs/user/" + owner.getUsername())
						.header("Authorization", "Bearer " + ownerToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[*].id", hasItem(pendingId.intValue())))
				.andExpect(jsonPath("$.content[*].id", hasItem(privateId.intValue())));
		mockMvc.perform(get("/api/songs/" + privateId)
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/songs/" + pendingId + "/approve")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ACTIVE"))
				.andExpect(jsonPath("$.isPublic").value(true));
		mockMvc.perform(post("/api/admin/songs/" + declineId + "/decline")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"reason\":\"AUDIO_QUALITY\",\"note\":\"Please upload a cleaner master\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DECLINED"))
				.andExpect(jsonPath("$.moderationReason").value("AUDIO_QUALITY"))
				.andExpect(jsonPath("$.moderationNote").value("Please upload a cleaner master"));
		mockMvc.perform(get("/api/songs").header("Authorization", "Bearer " + ownerToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].id", hasItem(pendingId.intValue())))
				.andExpect(jsonPath("$[*].id", not(hasItem(privateId.intValue()))));

		String reportResponse = mockMvc.perform(post("/api/songs/" + pendingId + "/reports")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"reason\":\"COPYRIGHT\",\"description\":\"I own the original recording\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("OPEN"))
				.andExpect(jsonPath("$.songId").value(pendingId))
				.andReturn().getResponse().getContentAsString();
		long reportId = objectMapper.readTree(reportResponse).get("id").asLong();
		mockMvc.perform(post("/api/songs/" + pendingId + "/reports")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"reason\":\"COPYRIGHT\"}"))
				.andExpect(status().isConflict());
		mockMvc.perform(post("/api/songs/" + privateId + "/reports")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"reason\":\"OTHER\"}"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/admin/reports/songs")
						.param("status", "OPEN")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[*].id", hasItem((int) reportId)));
		mockMvc.perform(patch("/api/admin/reports/songs/" + reportId)
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"RESOLVED\",\"note\":\"Reviewed claim\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("RESOLVED"))
				.andExpect(jsonPath("$.resolutionNote").value("Reviewed claim"));
	}

	@Test
	@Transactional
	void userUploadStoresPendingSongAndSelectedVisibility() throws Exception {
		User user = usersRepository.findByUsername("demo").orElseThrow();
		String token = jwtService.generateToken(user.getUsername(), user.getId());
		Long genreId = jdbcTemplate.queryForObject(
				"INSERT INTO genres (name) VALUES (?) RETURNING id", Long.class, "Upload test " + java.util.UUID.randomUUID());
		when(cloudinaryService.uploadUserAudio(any(), anyLong(), anyLong(), anyBoolean()))
				.thenReturn(Map.of("secure_url", "https://cdn.example/user/authenticated-audio.mp3",
						"public_id", "MusicApp/User/audio", "duration", 186));
		when(cloudinaryService.uploadUserCover(any(), anyLong(), anyLong(), anyBoolean()))
				.thenReturn(Map.of("secure_url", "https://cdn.example/user/authenticated-cover.png",
						"public_id", "MusicApp/Users/cover"));

		MockMultipartFile song = new MockMultipartFile(
				"song", "", MediaType.APPLICATION_JSON_VALUE,
				("{\"title\":\"User uploaded song\",\"description\":\"Upload integration test\","
						+ "\"genreId\":" + genreId + ",\"isPublic\":false}").getBytes());
		MockMultipartFile audio = new MockMultipartFile(
				"file", "user-track.mp3", "audio/mpeg", new byte[]{'I', 'D', '3', 1, 2, 3});
		MockMultipartFile cover = new MockMultipartFile(
				"image", "user-cover.png", "image/png",
				new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A});

		mockMvc.perform(multipart("/api/songs")
						.file(song)
						.file(audio)
						.file(cover)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.title").value("User uploaded song"))
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andExpect(jsonPath("$.isPublic").value(false))
				.andExpect(jsonPath("$.duration").value(186))
				.andExpect(jsonPath("$.fileUrl").value("https://cdn.example/user/authenticated-audio.mp3"))
				.andExpect(jsonPath("$.coverUrl").value("https://cdn.example/user/authenticated-cover.png"));
	}

	private Long insertSong(Long uploaderId, String title, String status, boolean isPublic) {
		return jdbcTemplate.queryForObject("""
				INSERT INTO songs (uploader_user_id, title, status, is_public, created_at, updated_at)
				VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
				RETURNING id
				""", Long.class, uploaderId, title, status, isPublic);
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

	@Test
	@Transactional
	void adminOperationsPersistCampaignsBannersAndConfigurationAndReturnLiveStats() throws Exception {
		User admin = usersRepository.findByUsername("admin").orElseThrow();
		String token = jwtService.generateToken(admin.getUsername(), admin.getId());

		mockMvc.perform(get("/api/admin/dashboard")
						.param("days", "7")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.rangeDays").value(7))
				.andExpect(jsonPath("$.activity.length()").value(7))
				.andExpect(jsonPath("$.totalUsers").isNumber());

		String bannerResponse = mockMvc.perform(post("/api/admin/banners")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"Live campaign\",\"eyebrow\":\"Now playing\",\"description\":\"Campaign description\",\"buttonLabel\":\"Listen now\",\"placement\":\"Homepage · Featured\",\"targetUrl\":\"/home\",\"imageFit\":\"contain\",\"imagePosition\":\"top\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("DRAFT"))
				.andExpect(jsonPath("$.description").value("Campaign description"))
				.andExpect(jsonPath("$.imageFit").value("contain"))
				.andExpect(jsonPath("$.imagePosition").value("top"))
				.andReturn().getResponse().getContentAsString();
		long bannerId = objectMapper.readTree(bannerResponse).get("id").asLong();
		mockMvc.perform(patch("/api/admin/banners/" + bannerId + "/status")
						.param("status", "LIVE")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("LIVE"));
		mockMvc.perform(get("/api/banners/active"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value(bannerId));

		mockMvc.perform(post("/api/admin/languages")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"fr\",\"name\":\"Français\",\"status\":\"DRAFT\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.code").value("fr"));
		mockMvc.perform(put("/api/admin/languages/fr")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"fr\",\"name\":\"Français\",\"status\":\"PUBLISHED\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PUBLISHED"));
		mockMvc.perform(post("/api/admin/theme-colors")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Integration violet\",\"hex\":\"#654321\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.hex").value("#654321"));
		mockMvc.perform(get("/api/config/theme"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(3));
		mockMvc.perform(put("/api/admin/theme-colors/PRIMARY")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Primary\",\"hex\":\"#123ABC\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.hex").value("#123ABC"));
		mockMvc.perform(get("/api/config/theme"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.colorKey == 'PRIMARY')].hex").value(hasItem("#123ABC")));
		mockMvc.perform(delete("/api/admin/theme-colors/1")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isConflict());

		mockMvc.perform(post("/api/admin/notifications")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"Platform update\",\"message\":\"A saved in-app notification\",\"audience\":\"ALL\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.recipientCount").isNumber())
				.andExpect(jsonPath("$.audience").value("ALL"));

		User listener = usersRepository.findByUsername("demo").orElseThrow();
		String listenerToken = jwtService.generateToken(listener.getUsername(), listener.getId());
		String inboxResponse = mockMvc.perform(get("/api/notifications/me")
						.header("Authorization", "Bearer " + listenerToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].title").value("Platform update"))
				.andReturn().getResponse().getContentAsString();
		long notificationId = objectMapper.readTree(inboxResponse).get("content").get(0).get("id").asLong();
		mockMvc.perform(get("/api/notifications/me/unread-count")
						.header("Authorization", "Bearer " + listenerToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.count").isNumber());
		mockMvc.perform(patch("/api/notifications/me/" + notificationId + "/read")
						.header("Authorization", "Bearer " + listenerToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.read").value(true));
		mockMvc.perform(get("/api/admin/audit-logs")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").isNumber())
				.andExpect(jsonPath("$.content[0].action").exists());
		mockMvc.perform(get("/api/admin/media/images")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isArray());
		MockMultipartFile invalidImage = new MockMultipartFile(
				"file", "not-an-image.txt", "text/plain", "not an image".getBytes());
		mockMvc.perform(multipart("/api/admin/media/images")
						.file(invalidImage)
						.param("filename", "invalid image")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest());
		MockMultipartFile imageWithInvalidSignature = new MockMultipartFile(
				"file", "not-really-an-image.png", "image/png", "plain text".getBytes());
		mockMvc.perform(multipart("/api/admin/media/images")
						.file(imageWithInvalidSignature)
						.param("filename", "invalid signature")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest());
	}
}
