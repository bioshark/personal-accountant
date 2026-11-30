package org.roly.personalaccountant.domain.model.services;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
public class DiskService {

    private final JsonMapper jsonMapper;

    @Autowired
    public DiskService(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public <T> T readSave(String filePath, Class<T> type) throws IOException {

        try (InputStream is = Files.newInputStream(Path.of(filePath))) {
            return jsonMapper.readValue(is, type);
        }
    }

    public void writeToJson(Object object, String filePath) throws IOException {
        try (OutputStream os = Files.newOutputStream(Path.of(filePath))) {
            jsonMapper.writeValue(os, object);
        }
    }

}
