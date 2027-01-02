package com.dustu.common.web;

import java.util.function.Consumer;

/**
 * {@code PATCH} isteğindeki bir alan. Gönderilmeyen alan {@code isPresent() == false} olur,
 * {@code null} gönderilen alan vardır ve değeri boştur.
 *
 * <p>Kurallar içteki türe yazılır ve yalnızca alan gönderildiyse denetlenir:
 * {@code Patch<@NotNull @Size(max = 100) String> fullName}.
 */
public final class Patch<T> {

    private static final Patch<?> ABSENT = new Patch<>(false, null);

    private final boolean present;
    private final T value;

    private Patch(boolean present, T value) {
        this.present = present;
        this.value = value;
    }

    @SuppressWarnings("unchecked")
    public static <T> Patch<T> absent() {
        return (Patch<T>) ABSENT;
    }

    public static <T> Patch<T> of(T value) {
        return new Patch<>(true, value);
    }

    public boolean isPresent() {
        return present;
    }

    /** Gönderilen değer. Alan gönderilmediyse de {@code null} döner. */
    public T value() {
        return value;
    }

    public void ifPresent(Consumer<? super T> action) {
        if (present) {
            action.accept(value);
        }
    }
}
