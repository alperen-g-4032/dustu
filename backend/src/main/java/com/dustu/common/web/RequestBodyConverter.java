package com.dustu.common.web;

import com.dustu.common.error.InvalidBodyException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.core.ResolvableType;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Jackson ilk tür hatasında durur, oysa bütün hatalı alanlar birlikte dönmelidir. Okuma başarısız
 * olursa hatalı alanlar tek tek boşaltılıp yeniden okunur ve {@link InvalidBodyException} ile bildirilir.
 */
class RequestBodyConverter extends JacksonJsonHttpMessageConverter {

    RequestBodyConverter(JsonMapper mapper) {
        super(mapper);
    }

    @Override
    public Object read(ResolvableType type, HttpInputMessage input, Map<String, Object> hints) throws IOException {
        byte[] bytes = input.getBody().readAllBytes();
        HttpInputMessage buffered = new BufferedInput(bytes, input.getHeaders());
        try {
            return super.read(type, buffered, hints);
        } catch (HttpMessageConversionException ex) {
            if (ex.getCause() instanceof JacksonException cause) {
                throw collectInvalidFields(type, bytes, buffered, cause, ex);
            }
            throw ex;
        }
    }

    private RuntimeException collectInvalidFields(
            ResolvableType type, byte[] bytes, HttpInputMessage input, JacksonException first,
            HttpMessageConversionException original) {
        JsonMapper mapper = getMapper();
        List<String> invalidFields = new ArrayList<>();
        JacksonException error = first;
        try {
            JsonNode tree = mapper.readTree(bytes);
            while (true) {
                List<String> path = fieldPath(error);
                String field = String.join(".", path);
                if (invalidFields.contains(field) || !clear(tree, path)) {
                    return original;
                }
                invalidFields.add(field);
                try {
                    Object body = mapper.treeToValue(tree, mapper.constructType(type.getType()));
                    return new InvalidBodyException(body, invalidFields, input, first);
                } catch (JacksonException next) {
                    error = next;
                }
            }
        } catch (JacksonException malformed) {
            return original;
        }
    }

    /** Hatalı alanın yolu. Hata bir listenin içindeyse listenin kendisi döner. */
    private static List<String> fieldPath(JacksonException error) {
        return error.getPath().stream()
                .map(JacksonException.Reference::getPropertyName)
                .takeWhile(name -> name != null)
                .toList();
    }

    private static boolean clear(JsonNode tree, List<String> path) {
        if (path.isEmpty()) {
            return false;
        }
        JsonNode parent = tree;
        for (String name : path.subList(0, path.size() - 1)) {
            parent = parent.path(name);
        }
        if (parent instanceof ObjectNode object) {
            object.putNull(path.getLast());
            return true;
        }
        return false;
    }

    private record BufferedInput(byte[] bytes, HttpHeaders headers) implements HttpInputMessage {

        @Override
        public InputStream getBody() {
            return new ByteArrayInputStream(bytes);
        }

        @Override
        public HttpHeaders getHeaders() {
            return headers;
        }
    }
}
