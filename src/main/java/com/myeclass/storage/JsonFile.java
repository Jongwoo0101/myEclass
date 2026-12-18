package com.myeclass.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import java.util.function.Function;

/**
 * 값 하나를 JSON 파일 하나에 저장한다. 쓰는 도중 앱이 꺼져도 이전 파일이 남도록 임시 파일에 쓴 뒤 바꿔치기한다.
 * 본인만 읽을 수 있는 권한으로 만든다.
 */
public final class JsonFile<T> {
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(LocalDateTime.class, text(LocalDateTime::parse))
            .registerTypeAdapter(LocalDate.class, text(LocalDate::parse))
            .registerTypeAdapter(LocalTime.class, text(LocalTime::parse))
            .create();

    private final Path path;
    private final Type type;

    public JsonFile(Path path, Type type) {
        this.path = path;
        this.type = type;
    }

    /** 파일이 없거나 읽을 수 없으면 비어 있다. 깨진 파일은 지우지 않고 .broken으로 남긴다. */
    public synchronized Optional<T> read() {
        if (!Files.exists(path)) {
            return Optional.empty();
        }
        try {
            T value = GSON.fromJson(Files.readString(path), type);
            return Optional.ofNullable(value);
        } catch (IOException e) {
            return Optional.empty();
        } catch (RuntimeException e) {
            // 형식이 다르면 Gson이 JsonParseException 외에 레코드 생성자의 예외도 그대로 던진다.
            keepBroken();
            return Optional.empty();
        }
    }

    public synchronized void write(T value) throws IOException {
        Files.createDirectories(path.getParent());
        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        Files.writeString(temp, GSON.toJson(value, type));
        if (Files.getFileStore(temp).supportsFileAttributeView("posix")) {
            Files.setPosixFilePermissions(temp, PosixFilePermissions.fromString("rw-------"));
        }
        try {
            Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public synchronized void delete() throws IOException {
        Files.deleteIfExists(path);
    }

    private void keepBroken() {
        try {
            Files.move(path, path.resolveSibling(path.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
            // 옮기지 못해도 다음 저장 때 새 파일로 바뀐다.
        }
    }

    private static <V> TypeAdapter<V> text(Function<String, V> parser) {
        return new TypeAdapter<>() {
            @Override
            public void write(JsonWriter out, V value) throws IOException {
                if (value == null) {
                    out.nullValue();
                } else {
                    out.value(value.toString());
                }
            }

            @Override
            public V read(JsonReader in) throws IOException {
                if (in.peek() == JsonToken.NULL) {
                    in.nextNull();
                    return null;
                }
                String raw = in.nextString();
                try {
                    return parser.apply(raw);
                } catch (RuntimeException e) {
                    throw new JsonParseException("날짜 형식이 아닙니다: " + raw, e);
                }
            }
        };
    }
}
