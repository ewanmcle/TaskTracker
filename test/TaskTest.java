import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import model.task;

class TaskTest {

	private task makeTask(LocalDate due) {
		return new task("Essay", "Write the essay", "ewan", due, task.Priority.HIGH);
	}

	@Test
	void newTaskHasSensibleDefaults() {
		LocalDate due = LocalDate.now().plusDays(3);
		task t = makeTask(due);
		assertEquals(0, t.getId());
		assertEquals("Essay", t.getField(task.Field.NAME));
		assertEquals("Write the essay", t.getField(task.Field.DESCRIPTION));
		assertEquals("ewan", t.getField(task.Field.CREATED_BY));
		assertNull(t.getField(task.Field.ASSIGNED_TO));
		assertEquals(LocalDate.now(), t.getField(task.Field.DATE_CREATED));
		assertNull(t.getField(task.Field.DATE_FINISHED));
		assertEquals(due, t.getField(task.Field.DUE_DATE));
		assertEquals(task.Priority.HIGH, t.getField(task.Field.PRIORITY));
		assertEquals(task.Status.NOT_STARTED, t.getField(task.Field.STATUS));
	}

	@Test
	void loadingConstructorKeepsEveryValue() {
		LocalDate created = LocalDate.of(2026, 11, 1);
		LocalDate finished = LocalDate.of(2026, 11, 5);
		LocalDate due = LocalDate.of(2026, 11, 10);
		task t = new task(42, "A", "d", "ewan", "sam", created, finished, due,
				task.Priority.LOW, task.Status.COMPLETE);
		assertEquals(42, t.getId());
		assertEquals("A", t.getField(task.Field.NAME));
		assertEquals("d", t.getField(task.Field.DESCRIPTION));
		assertEquals("ewan", t.getField(task.Field.CREATED_BY));
		assertEquals("sam", t.getField(task.Field.ASSIGNED_TO));
		assertEquals(created, t.getField(task.Field.DATE_CREATED));
		assertEquals(finished, t.getField(task.Field.DATE_FINISHED));
		assertEquals(due, t.getField(task.Field.DUE_DATE));
		assertEquals(task.Priority.LOW, t.getField(task.Field.PRIORITY));
		assertEquals(task.Status.COMPLETE, t.getField(task.Field.STATUS));
	}

	@Test
	void setIdChangesId() {
		task t = makeTask(null);
		t.setId(7);
		assertEquals(7, t.getId());
	}

	@Test
	void setFieldChangesEachKindOfField() {
		task t = makeTask(null);
		LocalDate due = LocalDate.of(2026, 12, 25);
		t.setField(task.Field.NAME, "Renamed");
		t.setField(task.Field.ASSIGNED_TO, "sam");
		t.setField(task.Field.DUE_DATE, due);
		t.setField(task.Field.PRIORITY, task.Priority.LOW);
		t.setField(task.Field.STATUS, task.Status.WIP);
		assertEquals("Renamed", t.getField(task.Field.NAME));
		assertEquals("sam", t.getField(task.Field.ASSIGNED_TO));
		assertEquals(due, t.getField(task.Field.DUE_DATE));
		assertEquals(task.Priority.LOW, t.getField(task.Field.PRIORITY));
		assertEquals(task.Status.WIP, t.getField(task.Field.STATUS));
	}

	@Test
	void setFieldWithWrongTypeThrows() {
		task t = makeTask(null);
		assertThrows(ClassCastException.class, () -> t.setField(task.Field.DUE_DATE, "tomorrow"));
		assertThrows(ClassCastException.class, () -> t.setField(task.Field.PRIORITY, "HIGH"));
		assertThrows(ClassCastException.class, () -> t.setField(task.Field.NAME, Integer.valueOf(5)));
	}

	@Test
	void getFieldAsTextIsLowercaseAndBlankForNull() {
		task t = makeTask(LocalDate.of(2026, 12, 1));
		assertEquals("essay", t.getFieldAsText(task.Field.NAME));
		assertEquals("high", t.getFieldAsText(task.Field.PRIORITY));
		assertEquals("not_started", t.getFieldAsText(task.Field.STATUS));
		assertEquals("2026-12-01", t.getFieldAsText(task.Field.DUE_DATE));
		assertEquals("", t.getFieldAsText(task.Field.ASSIGNED_TO));
		assertEquals("", t.getFieldAsText(task.Field.DATE_FINISHED));
	}

	@Test
	void toStringShowsMainDetails() {
		task t = makeTask(null);
		String text = t.toString();
		assertTrue(text.contains("Essay"));
		assertTrue(text.contains("HIGH"));
		assertTrue(text.contains("NOT_STARTED"));
	}
}
