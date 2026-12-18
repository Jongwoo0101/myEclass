package com.myeclass.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.myeclass.config.Settings;
import com.myeclass.crawler.LmsSnapshot;
import com.myeclass.crawler.MockLmsDataSource;
import com.myeclass.model.Course;
import com.myeclass.model.PersonalTask;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StorageTest {
    @TempDir
    Path directory;

    @Test
    void 학사_정보를_저장하고_그대로_되살린다() throws Exception {
        Clock clock = Clock.fixed(Instant.parse("2026-12-18T07:00:00Z"), ZoneId.of("Asia/Seoul"));
        LmsSnapshot snapshot = new MockLmsDataSource(clock).fetch(null, m -> {});
        Storage.in(directory).snapshot().write(StoredSnapshot.of(snapshot));
        LmsSnapshot restored = Storage.in(directory).snapshot().read().orElseThrow().toSnapshot();
        assertEquals(Set.copyOf(snapshot.items()), Set.copyOf(restored.items()));
        assertEquals(snapshot.courses(), restored.courses());
    }

    @Test
    void 내_할_일은_앱을_다시_켜도_남는다() throws Exception {
        TaskRepository tasks = new TaskRepository(Storage.in(directory).tasks());
        PersonalTask task = PersonalTask.create("복습", LocalDate.of(2026, 12, 19), LocalTime.of(15, 0), null);
        PersonalTask other = PersonalTask.create("장보기", null, null, new Course("os", "운영체제", true));
        tasks.save(task);
        tasks.save(other);
        tasks.save(task.withCompleted(true));
        tasks.delete(other.id());
        assertEquals(List.of(task.withCompleted(true)), new TaskRepository(Storage.in(directory).tasks()).all());
    }

    @Test
    void 깨진_파일은_지우지_않고_따로_남긴다() throws Exception {
        Files.writeString(directory.resolve("tasks.json"), "[{\"id\": ");
        assertTrue(Storage.in(directory).tasks().read().isEmpty());
        assertTrue(Files.exists(directory.resolve("tasks.json.broken")));
    }

    @Test
    void 본인만_읽을_수_있게_저장한다() throws Exception {
        Storage.in(directory).settings().write(Settings.DEFAULT);
        Path file = directory.resolve("settings.json");
        assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(file)));
        assertFalse(Files.exists(directory.resolve("settings.json.tmp")));
    }
}
