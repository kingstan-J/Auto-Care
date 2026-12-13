package com.autocare.location.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.config.AppProperties;
import com.autocare.location.dto.LocationConfigResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/v1/public/location-config")
public class PublicLocationController {

    private final AppProperties appProperties;

    public PublicLocationController(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @GetMapping
    public ApiResponse<LocationConfigResponse> getLocationConfig() {
        AppProperties.Workshop ws = appProperties.getWorkshop();
        AppProperties.GoogleMaps maps = appProperties.getGoogleMaps();
        double lat = maps.getLatitude();
        double lng = maps.getLongitude();
        String directionsUrl = String.format(
                Locale.ROOT,
                "https://www.google.com/maps/dir/?api=1&destination=%.6f,%.6f",
                lat,
                lng
        );

        LocationConfigResponse.ServiceLocationItem primaryBay = new LocationConfigResponse.ServiceLocationItem(
                ws.getName(),
                "Main Service & Inspection Center",
                ws.getAddress(),
                lat,
                lng,
                "Mon-Sat: 08:00 AM - 07:00 PM",
                ws.getPhone(),
                directionsUrl
        );

        LocationConfigResponse response = new LocationConfigResponse(
                ws.getName(),
                ws.getAddress(),
                ws.getPhone(),
                ws.getEmail(),
                lat,
                lng,
                maps.getPlaceLabel(),
                directionsUrl,
                List.of(primaryBay)
        );
        return ApiResponse.ok(response);
    }
}
