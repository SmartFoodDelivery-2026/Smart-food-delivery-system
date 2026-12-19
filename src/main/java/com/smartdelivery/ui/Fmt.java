package com.smartdelivery.ui;

import com.smartdelivery.domain.OrderStatus;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/**
 * Text formatting for the user interface.
 */
public final class Fmt {

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);

    private Fmt() {
    }

    public static String money(double amount) {
        return String.format(Locale.ENGLISH, "NIS %.2f", amount);
    }

    public static String number(double value) {
        return value == Math.rint(value)
                ? String.format(Locale.ENGLISH, "%.0f", value)
                : String.format(Locale.ENGLISH, "%.2f", value);
    }

    public static String weight(double kg) {
        return kg > 0 ? String.format(Locale.ENGLISH, "%.2f kg", kg) : "-";
    }

    /** Formats a stored ISO date-time, or "-" when it is missing. */
    public static String dateTime(String iso) {
        if (iso == null || iso.isBlank()) {
            return "-";
        }

        try {
            return LocalDateTime.parse(iso).format(DATE_TIME);
        } catch (DateTimeParseException e) {
            return iso;
        }
    }

    public static String status(OrderStatus status) {
        switch (status) {
            case PENDING:
                return "Pending";
            case CONFIRMED:
                return "Confirmed";
            case PREPARING:
                return "Preparing";
            case READY:
                return "Ready";
            case OUT_FOR_DELIVERY:
                return "Out for delivery";
            case DELIVERED:
                return "Delivered";
            default:
                return "Cancelled";
        }
    }

    public static String statusStyle(OrderStatus status) {
        switch (status) {
            case PENDING:
                return "badge-pending";
            case CONFIRMED:
                return "badge-confirmed";
            case PREPARING:
                return "badge-preparing";
            case READY:
                return "badge-ready";
            case OUT_FOR_DELIVERY:
                return "badge-out";
            case DELIVERED:
                return "badge-delivered";
            default:
                return "badge-cancelled";
        }
    }
}
