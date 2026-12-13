package com.autocare.location.dto;

import java.util.List;

public record LocationConfigResponse(
        String workshopName,
        String address,
        String phone,
        String email,
        double latitude,
        double longitude,
        String placeLabel,
        String directionsUrl,
        List<ServiceLocationItem> serviceLocations
) {
    public record ServiceLocationItem(
            String name,
            String type,
            String address,
            double latitude,
            double longitude,
            String hours,
            String phone,
            String directionsUrl
    ) {
    }
}
