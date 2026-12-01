import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.ArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import model.User;
import model.UserDatabaseHandler;

/**
 * Tests UserDatabaseHandler: signing up, logging in, and the rest of the users table.
 * Each test gets its own SQLite file in a temp folder, so the real tasktracker.db is never touched.
 */
class UserDatabaseHandlerTest {

	@TempDir
	Path tempDir;

	private String dbFile;
	private UserDatabaseHandler users;

	@BeforeEach
	void open() {
		dbFile = tempDir.resolve("users.db").toString();
		users = new UserDatabaseHandler(dbFile);
	}

	@AfterEach
	void close() {
		users.close();
	}

	private UserDatabaseHandler reopen() {
		users.close();
		users = new UserDatabaseHandler(dbFile);
		return users;
	}

	@Test
	void startsWithNoUsers() {
		assertTrue(users.getAllUsers().isEmpty());
	}

	@Test
	void addUserSavesTheUser() {
		assertTrue(users.addUser("ewan", "ewan@example.com", "pw1"));
		User saved = users.findByUsername("ewan");
		assertNotNull(saved);
		assertTrue(saved.getId() > 0);
		assertEquals("ewan@example.com", saved.getEmail());
		assertNotNull(saved.getDateCreated());
	}

	@Test
	void addUserRefusesTakenUsername() {
		users.addUser("ewan", "ewan@example.com", "pw1");
		assertFalse(users.addUser("ewan", "other@example.com", "pw2"));
		assertEquals(1, users.getAllUsers().size());
	}

	@Test
	void addUserRefusesTakenEmail() {
		users.addUser("ewan", "ewan@example.com", "pw1");
		assertFalse(users.addUser("seb", "ewan@example.com", "pw2"));
		assertNull(users.findByUsername("seb"));
	}

	@Test
	void passwordIsSavedAsAHashNotPlainText() {
		users.addUser("ewan", "ewan@example.com", "pw1");
		String hash = users.findByUsername("ewan").getPasswordHash();
		assertNotEquals("pw1", hash);
		assertEquals(64, hash.length());   // SHA-256 is 64 hex characters
	}

	@Test
	void checkPasswordAcceptsTheRightPassword() {
		users.addUser("ewan", "ewan@example.com", "pw1");
		assertTrue(users.checkPassword("ewan", "pw1"));
	}

	@Test
	void checkPasswordRefusesTheWrongPassword() {
		users.addUser("ewan", "ewan@example.com", "pw1");
		assertFalse(users.checkPassword("ewan", "nope"));
		assertFalse(users.checkPassword("ewan", ""));
	}

	@Test
	void checkPasswordRefusesUnknownUser() {
		assertFalse(users.checkPassword("ghost", "pw1"));
	}

	@Test
	void usernamesAreCaseSensitive() {
		users.addUser("ewan", "ewan@example.com", "pw1");
		assertFalse(users.checkPassword("EWAN", "pw1"));
		assertFalse(users.usernameExists("EWAN"));
	}

	@Test
	void existsChecks() {
		users.addUser("ewan", "ewan@example.com", "pw1");
		assertTrue(users.usernameExists("ewan"));
		assertTrue(users.emailExists("ewan@example.com"));
		assertFalse(users.usernameExists("seb"));
		assertFalse(users.emailExists("seb@example.com"));
	}

	@Test
	void findMissingUserReturnsNull() {
		assertNull(users.findByUsername("ghost"));
		assertNull(users.findById(999));
	}

	@Test
	void findByIdMatchesFindByUsername() {
		users.addUser("ewan", "ewan@example.com", "pw1");
		int id = users.findByUsername("ewan").getId();
		assertEquals("ewan", users.findById(id).getUsername());
	}

	@Test
	void getAllUsersInTheOrderTheyJoined() {
		users.addUser("ewan", "ewan@example.com", "pw1");
		users.addUser("seb", "seb@example.com", "pw2");
		ArrayList<User> all = users.getAllUsers();
		assertEquals(2, all.size());
		assertEquals("ewan", all.get(0).getUsername());
		assertEquals("seb", all.get(1).getUsername());
	}

	@Test
	void updateUserSavesChanges() {
		users.addUser("ewan", "ewan@example.com", "pw1");
		User u = users.findByUsername("ewan");
		u.setEmail("new@example.com");
		assertTrue(users.updateUser(u));
		assertEquals("new@example.com", reopen().findByUsername("ewan").getEmail());
	}

	@Test
	void updateUserRefusesSomeoneElsesUsernameOrEmail() {
		users.addUser("ewan", "ewan@example.com", "pw1");
		users.addUser("seb", "seb@example.com", "pw2");
		User seb = users.findByUsername("seb");

		seb.setUsername("ewan");
		assertFalse(users.updateUser(seb));

		seb.setUsername("seb");
		seb.setEmail("ewan@example.com");
		assertFalse(users.updateUser(seb));
		assertEquals("seb@example.com", users.findByUsername("seb").getEmail());
	}

	@Test
	void updateUserRefusesUnsavedOrNullUser() {
		assertFalse(users.updateUser(new User("ghost", "g@example.com", "hash")));
		assertFalse(users.updateUser(null));
	}

	@Test
	void deleteUserRemovesThem() {
		users.addUser("ewan", "ewan@example.com", "pw1");
		int id = users.findByUsername("ewan").getId();
		assertTrue(users.deleteUser(id));
		assertFalse(users.deleteUser(id));
		assertFalse(users.checkPassword("ewan", "pw1"));
	}

	@Test
	void usersSurviveReopening() {
		users.addUser("ewan", "ewan@example.com", "pw1");
		assertTrue(reopen().checkPassword("ewan", "pw1"));
	}
}
