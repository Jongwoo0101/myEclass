package com.myeclass.storage;

import com.google.gson.reflect.TypeToken;
import com.myeclass.config.Settings;
import com.myeclass.model.PersonalTask;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** 앱이 쓰는 파일 모음. 비밀번호, 쿠키, API 키는 여기에 들어가지 않는다. */
public record Storage(
        JsonFile<StoredSnapshot> snapshot,
        JsonFile<List<PersonalTask>> tasks,
        JsonFile<Map<String, StoredSummary>> summaries,
        JsonFile<Settings> settings) {

    public static Storage in(Path directory) {
        return new Storage(
                new JsonFile<>(directory.resolve("eclass.json"), StoredSnapshot.class),
                new JsonFile<>(directory.resolve("tasks.json"), new TypeToken<List<PersonalTask>>() {}.getType()),
                new JsonFile<>(directory.resolve("summaries.json"),
                        new TypeToken<Map<String, StoredSummary>>() {}.getType()),
                new JsonFile<>(directory.resolve("settings.json"), Settings.class));
    }
}
