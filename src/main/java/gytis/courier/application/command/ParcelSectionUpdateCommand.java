package gytis.courier.application.command;

import gytis.courier.domain.order.ParcelStatus;

public record ParcelSectionUpdateCommand(
        ParcelStatus status,
        String contents
) {
}
