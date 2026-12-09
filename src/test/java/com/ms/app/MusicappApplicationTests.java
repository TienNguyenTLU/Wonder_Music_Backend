package com.ms.app;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest
class MusicappApplicationTests {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void contextLoads() {
	}

	@Test
	void createsEveryTableFromTheErd() {
		List<String> expectedTables = List.of(
				"users", "artists", "genres", "tags", "songs", "song_genres", "song_tags",
				"song_artists", "playlists", "playlist_songs", "history", "song_daily_stats",
				"user_likes", "comments", "follows", "notifications", "reports", "roles",
				"permissions", "role_permissions", "user_roles", "refresh_tokens",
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
}
