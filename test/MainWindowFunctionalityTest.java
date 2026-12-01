import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.GraphicsEnvironment;
import java.nio.file.Path;
import java.util.ArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import controller.MainWindowFunctionality;
import model.TaskListHandler;
import model.task;
import view.MainWindowFrame;
import view.TaskForm;

/**
 * Tests the logic in MainWindowFunctionality.refreshTable(): the Show box, the
 * "My tasks only" box, the Sort by box, and the counts in the status bar.
 *
 * Instead of clicking real controls, it uses FakeMainWindow (at the bottom), which extends
 * MainWindowFrame and pretends the three controls are set to whatever the test wants.
 * It also remembers the rows that would have gone into the table.
 *
 * Making a window needs a screen, so these tests are skipped on a machine without one.
 * They run normally in Eclipse.
 */
class MainWindowFunctionalityTest {

	@TempDir
	Path tempDir;

	private TaskListHandler tasks;
	private FakeMainWindow window;
	private MainWindowFunctionality functionality;

	@BeforeEach
	void open() {
		assumeFalse(GraphicsEnvironment.isHeadless(), "needs a screen to make a window");
		tasks = new TaskListHandler(tempDir.resolve("tasks.db").toString());

		// ewan is logged in
		window = new FakeMainWindow("ewan", tasks);
		functionality = new MainWindowFunctionality(window, "ewan", tasks, null);

		// A: made by ewan, nobody assigned, WIP, LOW
		// B: made by seb, assigned to ewan, NOT_STARTED, HIGH
		// C: made by seb, nobody assigned, COMPLETE, MEDIUM
		// D: made by seb, assigned to sam, WIP, MEDIUM
		task a = tasks.addTask("A", "d", "ewan", null, task.Priority.LOW);
		tasks.changeStatus(a.getId(), task.Status.WIP);
		task b = tasks.addTask("B", "d", "seb", null, task.Priority.HIGH);
		tasks.assignTask(b.getId(), "ewan");
		task c = tasks.addTask("C", "d", "seb", null, task.Priority.MEDIUM);
		tasks.changeStatus(c.getId(), task.Status.COMPLETE);
		task d = tasks.addTask("D", "d", "seb", null, task.Priority.MEDIUM);
		tasks.assignTask(d.getId(), "sam");
		tasks.changeStatus(d.getId(), task.Status.WIP);
	}

	@AfterEach
	void close() {
		if (window != null) {
			window.dispose();
		}
		if (tasks != null) {
			tasks.close();
		}
	}

	// the Name column of every row in the table, top to bottom
	private ArrayList<Object> names() {
		ArrayList<Object> result = new ArrayList<Object>();
		for (Object[] row : window.rows) {
			result.add(row[0]);
		}
		return result;
	}

	@Test
	void myTasksOnlyShowsTasksIMadeOrWasGiven() {
		window.myTasksOnly = true;
		functionality.refreshTable();
		// A because ewan made it, B because it's assigned to ewan. Not C or D.
		assertEquals(2, window.rows.size());
		assertEquals("A", names().get(0));
		assertEquals("B", names().get(1));
	}

	@Test
	void turningOffMyTasksOnlyShowsEveryonesTasks() {
		window.myTasksOnly = false;
		functionality.refreshTable();
		assertEquals(4, window.rows.size());
	}

	@Test
	void showBoxOnlyShowsThatStatus() {
		window.myTasksOnly = false;
		window.statusFilter = "WIP";
		functionality.refreshTable();
		assertEquals(2, window.rows.size());
		assertEquals("A", names().get(0));
		assertEquals("D", names().get(1));
	}

	@Test
	void showBoxAndMyTasksOnlyWorkTogether() {
		window.myTasksOnly = true;
		window.statusFilter = "WIP";
		functionality.refreshTable();
		// D is WIP too, but it isn't ewan's
		assertEquals(1, window.rows.size());
		assertEquals("A", names().get(0));
	}

	@Test
	void sortByPriorityPutsHighFirst() {
		window.myTasksOnly = false;
		window.sortChoice = "Priority";
		functionality.refreshTable();
		assertEquals("B", names().get(0));   // HIGH
		assertEquals("A", names().get(3));   // LOW
	}

	@Test
	void sortByNameIsAToZ() {
		window.myTasksOnly = false;
		window.sortChoice = "Name";
		functionality.refreshTable();
		assertEquals("A", names().get(0));
		assertEquals("D", names().get(3));
	}

	@Test
	void unassignedTasksShowNobody() {
		window.myTasksOnly = false;
		functionality.refreshTable();
		Object[] rowA = window.rows.get(0);
		Object[] rowB = window.rows.get(1);
		assertEquals(TaskForm.NOBODY, rowA[5]);   // Assigned to column
		assertEquals("ewan", rowB[5]);
		assertEquals("seb", rowB[6]);             // Created by column
	}

	@Test
	void statusBarCountsWhatIsShowing() {
		window.myTasksOnly = false;
		functionality.refreshTable();
		assertEquals("4 tasks", window.countText);
		assertEquals("2 in progress, 1 completed", window.progressText);
	}

	@Test
	void statusBarSaysOneTaskNotOneTasks() {
		window.myTasksOnly = true;
		window.statusFilter = "NOT_STARTED";
		functionality.refreshTable();
		assertEquals("1 task", window.countText);
		assertEquals("0 in progress, 0 completed", window.progressText);
	}

	@Test
	void refreshingAgainDoesNotDoubleTheRows() {
		window.myTasksOnly = false;
		functionality.refreshTable();
		functionality.refreshTable();
		assertEquals(4, window.rows.size());
	}

	@Test
	void newTaskShowsUpOnTheNextRefresh() {
		window.myTasksOnly = true;
		functionality.refreshTable();
		assertEquals(2, window.rows.size());
		tasks.addTask("E", "d", "ewan", null, task.Priority.LOW);
		functionality.refreshTable();
		assertEquals(3, window.rows.size());
	}

	/**
	 * A main window whose controls the test can set directly.
	 * It also keeps the rows and status bar text that refreshTable() sends it.
	 */
	static class FakeMainWindow extends MainWindowFrame {

		private static final long serialVersionUID = 1L;

		String statusFilter = MainWindowFrame.ALL_STATUSES;
		String sortChoice = "Name";
		boolean myTasksOnly = true;
		ArrayList<Object[]> rows = new ArrayList<Object[]>();
		String countText = "";
		String progressText = "";
		boolean ready;   // false while MainWindowFrame's constructor runs, so it skips its own refresh

		FakeMainWindow(String currentUser, TaskListHandler tasks) {
			super(currentUser, tasks, null);
			ready = true;
		}

		@Override
		public boolean isFinishedBuilding() {
			return ready;
		}

		@Override
		public String getStatusFilterChoice() {
			return statusFilter;
		}

		@Override
		public String getSortChoice() {
			return sortChoice;
		}

		@Override
		public boolean isMyTasksOnly() {
			return myTasksOnly;
		}

		@Override
		public void clearTable() {
			rows.clear();
		}

		@Override
		public void addTableRow(Object[] row) {
			rows.add(row);
		}

		@Override
		public void setCountText(String text) {
			countText = text;
		}

		@Override
		public void setProgressText(String text) {
			progressText = text;
		}
	}
}
