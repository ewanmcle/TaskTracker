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
 * Tests the list operations of TaskListHandler (adding, finding, changing, sorting, filtering).
 * (The old TaskList class was replaced by TaskListHandler.)
 */
class TaskListTest {

	@TempDir
	Path tempDir;

	private String dbFile;
	private TaskListHandler list;

	@BeforeEach
	void open() {
		dbFile = tempDir.resolve("tasks.db").toString();
		list = new TaskListHandler(dbFile);
	}

	@AfterEach
	void close() {
		list.close();
	}

	private task make(String name, String by, LocalDate due) {
		return new task(name, "desc", by, due, task.Priority.MEDIUM);
	}

	private TaskListHandler reopen() {
		list.close();
		list = new TaskListHandler(dbFile);
		return list;
	}

	// the handler gives back new objects each time, so compare by id
	private ArrayList<Integer> ids(ArrayList<task> tasks) {
		ArrayList<Integer> result = new ArrayList<Integer>();
		for (task t : tasks) {
			result.add(t.getId());
		}
		return result;
	}

	@Test
	void startsEmpty() {
		assertTrue(list.isEmpty());
		assertEquals(0, list.size());
	}

	@Test
	void addTaskGivesIdAndSaves() {
		task t = make("A", "ewan", null);
		list.addTask(t);
		assertTrue(t.getId() > 0);
		task found = list.getTaskById(t.getId());
		assertNotNull(found);
		assertEquals("A", found.getField(task.Field.NAME));
		assertEquals(1, reopen().size());
	}

	@Test
	void addFromPartsReturnsSavedTask() {
		task t = list.addTask("A", "d", "ewan", LocalDate.of(2026, 12, 1), task.Priority.HIGH);
		assertTrue(t.getId() > 0);
		assertEquals(task.Priority.HIGH, list.getTaskById(t.getId()).getField(task.Field.PRIORITY));
	}

	@Test
	void addNullThrows() {
		assertThrows(IllegalArgumentException.class, () -> list.addTask((task) null));
	}

	@Test
	void getTaskByIdMissingReturnsNull() {
		assertNull(list.getTaskById(999));
	}

	@Test
	void removeTaskDeletesFromDatabase() {
		task t = make("A", "ewan", null);
		list.addTask(t);
		assertTrue(list.removeTask(t.getId()));
		assertFalse(list.removeTask(t.getId()));
		assertTrue(reopen().isEmpty());
	}

	@Test
	void changeStatusSetsAndClearsDateFinished() {
		task t = make("A", "ewan", null);
		list.addTask(t);
		assertTrue(list.changeStatus(t.getId(), task.Status.COMPLETE));
		assertFalse(list.changeStatus(999, task.Status.COMPLETE));
		task loaded = reopen().getTaskById(t.getId());
		assertEquals(task.Status.COMPLETE, loaded.getField(task.Field.STATUS));
		assertEquals(LocalDate.now(), loaded.getField(task.Field.DATE_FINISHED));

		assertTrue(list.changeStatus(t.getId(), task.Status.WIP));
		loaded = list.getTaskById(t.getId());
		assertEquals(task.Status.WIP, loaded.getField(task.Field.STATUS));
		assertNull(loaded.getField(task.Field.DATE_FINISHED));
	}

	@Test
	void assignTaskSaves() {
		task t = make("A", "ewan", null);
		list.addTask(t);
		assertTrue(list.assignTask(t.getId(), "sam"));
		assertFalse(list.assignTask(999, "sam"));
		assertEquals("sam", reopen().getTaskById(t.getId()).getField(task.Field.ASSIGNED_TO));
	}

	@Test
	void changeFieldSaves() {
		task t = make("A", "ewan", null);
		list.addTask(t);
		assertTrue(list.changeField(t.getId(), task.Field.NAME, "Renamed"));
		assertTrue(list.changeField(t.getId(), task.Field.PRIORITY, task.Priority.HIGH));
		assertFalse(list.changeField(999, task.Field.NAME, "x"));
		task loaded = reopen().getTaskById(t.getId());
		assertEquals("Renamed", loaded.getField(task.Field.NAME));
		assertEquals(task.Priority.HIGH, loaded.getField(task.Field.PRIORITY));
	}

	@Test
	void getAllTasksReturnsCopy() {
		list.addTask(make("A", "ewan", null));
		ArrayList<task> copy = list.getAllTasks();
		copy.clear();
		assertEquals(1, list.size());
	}

	@Test
	void filterByTextIgnoresCase() {
		task mine = make("Mine", "ewan", null);
		task theirs = make("Theirs", "sam", null);
		list.addTask(mine);
		list.addTask(theirs);
		ArrayList<task> result = list.filterBy(task.Field.CREATED_BY, "EWAN");
		assertEquals(1, result.size());
		assertEquals(mine.getId(), result.get(0).getId());
	}

	@Test
	void filterByStatusAndNull() {
		task a = make("A", "ewan", null);
		task b = make("B", "ewan", null);
		list.addTask(a);
		list.addTask(b);
		list.changeStatus(a.getId(), task.Status.COMPLETE);
		list.assignTask(b.getId(), "sam");

		ArrayList<task> done = list.filterBy(task.Field.STATUS, task.Status.COMPLETE);
		assertEquals(1, done.size());
		assertEquals(a.getId(), done.get(0).getId());

		ArrayList<task> unassigned = list.filterBy(task.Field.ASSIGNED_TO, null);
		assertEquals(1, unassigned.size());
		assertEquals(a.getId(), unassigned.get(0).getId());
	}

	@Test
	void sortByDueDatePutsNoDateFirstWhenAscending() {
		task late = make("Late", "ewan", LocalDate.of(2026, 12, 20));
		task none = make("None", "ewan", null);
		task early = make("Early", "ewan", LocalDate.of(2026, 12, 1));
		list.addTask(late);
		list.addTask(none);
		list.addTask(early);

		ArrayList<task> ascending = list.sortBy(task.Field.DUE_DATE, true);
		assertEquals(none.getId(), ascending.get(0).getId());
		assertEquals(early.getId(), ascending.get(1).getId());
		assertEquals(late.getId(), ascending.get(2).getId());

		ArrayList<task> descending = list.sortBy(task.Field.DUE_DATE, false);
		assertEquals(late.getId(), descending.get(0).getId());
		assertEquals(early.getId(), descending.get(1).getId());
		assertEquals(none.getId(), descending.get(2).getId());
	}

	@Test
	void sortByPriorityUsesEnumOrder() {
		task high = new task("H", "d", "ewan", null, task.Priority.HIGH);
		task low = new task("L", "d", "ewan", null, task.Priority.LOW);
		task medium = new task("M", "d", "ewan", null, task.Priority.MEDIUM);
		list.addTask(high);
		list.addTask(low);
		list.addTask(medium);
		ArrayList<Integer> order = ids(list.sortBy(task.Field.PRIORITY, true));
		assertEquals(low.getId(), (int) order.get(0));
		assertEquals(medium.getId(), (int) order.get(1));
		assertEquals(high.getId(), (int) order.get(2));
	}

	@Test
	void sortByNameIgnoresCase() {
		task b = make("banana", "ewan", null);
		task a = make("Apple", "ewan", null);
		list.addTask(b);
		list.addTask(a);
		ArrayList<task> sorted = list.sortBy(task.Field.NAME, true);
		assertEquals(a.getId(), sorted.get(0).getId());
		assertEquals(b.getId(), sorted.get(1).getId());
	}

	// TaskListHandler doesn't know about users (UserDatabaseHandler does), so it saves any
	// username it's given. The app only offers real usernames in the Assign list, so this
	// can't happen through the UI. This test pins down that behavior so a change to it is noticed.
	@Test
	void assignTaskAcceptsAUsernameThatDoesNotExist() {
		task t = make("A", "ewan", null);
		list.addTask(t);
		assertTrue(list.assignTask(t.getId(), "ghost"));
		assertEquals("ghost", reopen().getTaskById(t.getId()).getField(task.Field.ASSIGNED_TO));
	}

	@Test
	void assignTaskToNullUnassigns() {
		task t = make("A", "ewan", null);
		list.addTask(t);
		list.assignTask(t.getId(), "sam");
		assertTrue(list.assignTask(t.getId(), null));
		assertNull(list.getTaskById(t.getId()).getField(task.Field.ASSIGNED_TO));
	}
}
