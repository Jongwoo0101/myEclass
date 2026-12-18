package com.myeclass.storage;

import com.myeclass.model.PersonalTask;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 직접 등록한 할 일. 바뀔 때마다 바로 저장한다. */
public final class TaskRepository {
    private final JsonFile<List<PersonalTask>> file;
    private final List<PersonalTask> tasks;

    public TaskRepository(JsonFile<List<PersonalTask>> file) {
        this.file = file;
        this.tasks = new ArrayList<>(file.read().orElse(List.of()));
    }

    public synchronized List<PersonalTask> all() {
        return List.copyOf(tasks);
    }

    public synchronized Optional<PersonalTask> find(String id) {
        return tasks.stream().filter(t -> t.id().equals(id)).findFirst();
    }

    /** 같은 id가 있으면 바꾸고, 없으면 추가한다. */
    public synchronized void save(PersonalTask task) throws IOException {
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).id().equals(task.id())) {
                tasks.set(i, task);
                file.write(List.copyOf(tasks));
                return;
            }
        }
        tasks.add(task);
        file.write(List.copyOf(tasks));
    }

    public synchronized void delete(String id) throws IOException {
        if (tasks.removeIf(t -> t.id().equals(id))) {
            file.write(List.copyOf(tasks));
        }
    }
}
