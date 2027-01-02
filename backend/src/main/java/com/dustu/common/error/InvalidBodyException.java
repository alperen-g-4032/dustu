package com.dustu.common.error;

import java.util.List;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageNotReadableException;

/**
 * JSON düzgün ama bazı alanların türü yanlış. {@code body}, yanlış alanlar boş bırakılarak okunan
 * nesnedir; kalan alanların kuralları bunun üzerinde denetlenir.
 */
public class InvalidBodyException extends HttpMessageNotReadableException {

    private final transient Object body;
    private final transient List<String> invalidFields;

    public InvalidBodyException(Object body, List<String> invalidFields, HttpInputMessage input, Throwable cause) {
        super("Türü yanlış alanlar: " + invalidFields, cause, input);
        this.body = body;
        this.invalidFields = invalidFields;
    }

    public Object body() {
        return body;
    }

    public List<String> invalidFields() {
        return invalidFields;
    }
}
