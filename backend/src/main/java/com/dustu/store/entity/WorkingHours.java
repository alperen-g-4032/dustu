package com.dustu.store.entity;

import com.fasterxml.jackson.annotation.JsonValue;
import java.time.DayOfWeek;
import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Pattern;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.annotation.JsonDeserialize;

/**
 * Haftalık çalışma saatleri, yazılmayan gün kapalıdır. İstekte, yanıtta ve veritabanında aynı biçimdedir:
 * {@code {"MONDAY": {"opens": "09:00", "closes": "18:30"}}}.
 */
@JsonDeserialize(using = WorkingHours.Reader.class)
public record WorkingHours(@JsonValue Map<DayOfWeek, Day> days) {

    /** Saatler {@code SS:DD} biçimindedir, bu yüzden metin olarak karşılaştırılabilir. */
    public record Day(String opens, String closes) {
    }

    /** Hatayı gün ya da saat için değil, bütün alan için bildirir; dokümandaki alan adı budur. */
    static class Reader extends ValueDeserializer<WorkingHours> {

        private static final Pattern TIME = Pattern.compile("([01][0-9]|2[0-3]):[0-5][0-9]");

        @Override
        public WorkingHours deserialize(JsonParser parser, DeserializationContext context) {
            JsonNode week = context.readTree(parser);
            if (!week.isObject()) {
                return invalid(context);
            }
            Map<DayOfWeek, Day> days = new EnumMap<>(DayOfWeek.class);
            for (Map.Entry<String, JsonNode> entry : week.properties()) {
                DayOfWeek day = dayOf(entry.getKey());
                String opens = time(entry.getValue().path("opens"));
                String closes = time(entry.getValue().path("closes"));
                if (day == null || opens == null || closes == null) {
                    return invalid(context);
                }
                days.put(day, new Day(opens, closes));
            }
            return new WorkingHours(days);
        }

        private static WorkingHours invalid(DeserializationContext context) {
            return context.reportInputMismatch(WorkingHours.class, "Geçersiz çalışma saati");
        }

        private static DayOfWeek dayOf(String name) {
            for (DayOfWeek day : DayOfWeek.values()) {
                if (day.name().equals(name)) {
                    return day;
                }
            }
            return null;
        }

        private static String time(JsonNode node) {
            return node.isString() && TIME.matcher(node.stringValue()).matches() ? node.stringValue() : null;
        }
    }
}
