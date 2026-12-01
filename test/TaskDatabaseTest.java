import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import model.TaskListHandler;
import model.task;

/**
 * Checks that TaskListHandler saves tasks to the SQLite file and reads them back correctly.
 * (The old TaskDatabase class was merged into TaskListHandler.)
 */
class TaskDatabaseTest {

	@TempDir
	Path tempDir;

	private String dbFile;
	private TaskListHandler db;

	@BeforeEach
	void open() {
		dbFile = tempDir.resolve("test.db").toString();
		db = new TaskListHandler(dbFile);
	}

	@AfterEach
	void close() {
		db.close();
	}

	@Test
	void startsEmpty() {
		assertTrue(db.getAllTasks().isEmpty());
		assertTrue(db.isEmpty());
	}

	@Test
	void insertGivesIdsAndRoundTripsEveryField() {
		task a = new task("A", "first", "ewan", LocalDate.of(2026, 12, 1), task.Priority.LOW);
		task b = new task("B", null, "sam", null, task.Priority.HIGH);
		db.addTask(a);
		db.addTask(b);
		assertTrue(a.getId() > 0);
		assertTrue(b.getId() > a.getId());

		ArrayList<task> loaded = db.getAllTasks();
		assertEquals(2, loaded.size());
		task la = loaded.get(0);
		assertEquals(a.getId(), la.getId());
		assertEquals("A", la.getField(task.Field.NAME));
		assertEquals("first", la.getField(task.Field.DESCRIPTION));
		assertEquals("ewan", la.getField(task.Field.CREATED_BY));
		assertNull(la.getField(task.Field.ASSIGNED_TO));
		assertEquals(a.getField(task.Field.DATE_CREATED), la.getField(task.Field.DATE_CREATED));
		assertNull(la.getField(task.Field.DATE_FINISHED));
		assertEquals(LocalDate.of(2026, 12, 1), la.getField(task.Field.DUE_DATE));
		assertEquals(task.Priority.LOW, la.getField(task.Field.PRIORITY));
		assertEquals(task.Status.NOT_STARTED, la.getField(task.Field.STATUS));

		task lb = loaded.get(1);
		assertNull(lb.getField(task.Field.DESCRIPTION));
		assertNull(lb.getField(task.Field.DUE_DATE));
		assertEquals(task.Priority.HIGH, lb.getField(task.Field.PRIORITY));
	}

	@Test
	void changesAreSaved() {
		task t = db.addTask("A", "d", "ewan", null, task.Priority.MEDIUM);
		db.changeField(t.getId(), task.Field.NAME, "A2");
		db.assignTask(t.getId(), "sam");
		db.changeStatus(t.getId(), task.Status.COMPLETE);

		task loaded = db.getTaskById(t.getId());
		assertEquals("A2", loaded.getField(task.Field.NAME));
		assertEquals("sam", loaded.getField(task.Field.ASSIGNED_TO));
		assertEquals(task.Status.COMPLETE, loaded.getField(task.Field.STATUS));
		assertEquals(LocalDate.now(), loaded.getField(task.Field.DATE_FINISHED));
	}

	@Test
	void deleteRemovesRow() {
		task t = db.addTask("A", "d", "ewan", null, task.Priority.MEDIUM);
		assertTrue(db.removeTask(t.getId()));
		assertTrue(db.getAllTasks().isEmpty());
	}

	@Test
	void dataSurvivesReopening() {
		db.addTask("A", "d", "ewan", null, task.Priority.MEDIUM);
		db.close();
		db = new TaskListHandler(dbFile);
		assertEquals(1, db.getAllTasks().size());
	}
}
