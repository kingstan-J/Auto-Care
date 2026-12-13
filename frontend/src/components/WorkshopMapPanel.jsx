import { useEffect, useState } from 'react';
import { ExternalLink, LocateFixed, MapPin, Navigation } from 'lucide-react';
import { workshopConfig } from '../config/workshopConfig';
import { fetchPublicLocationConfig } from '../services/workshopService';

export default function WorkshopMapPanel({ dark = false, showServiceLocations = true }) {
  const [config, setConfig] = useState(null);

  useEffect(() => {
    let active = true;
    fetchPublicLocationConfig()
      .then((res) => {
        if (active && res?.data) {
          setConfig(res.data);
        }
      })
      .catch(() => {
        // Fallback smoothly to static workshopConfig when offline
      });
    return () => {
      active = false;
    };
  }, []);

  const lat = config?.latitude ?? workshopConfig.location.latitude;
  const lng = config?.longitude ?? workshopConfig.location.longitude;
  const placeLabel = config?.placeLabel ?? workshopConfig.location.mapEmbedLabel;
  const address = config?.address ?? `${workshopConfig.contact.addressLine1}, ${workshopConfig.contact.cityRegion}`;
  const directionsUrl =
    config?.directionsUrl || `https://www.google.com/maps/dir/?api=1&destination=${lat},${lng}`;
  const apiKey = workshopConfig.location.googleMapsApiKey;
  const serviceLocations = Array.isArray(config?.serviceLocations) ? config.serviceLocations : [];

  return (
    <div
      className={`flex flex-col justify-between rounded-2xl p-6 shadow-sm sm:p-7 ${
        dark ? 'bg-[#0A1128] text-white shadow-lg' : 'border border-slate-200 bg-white text-slate-900'
      }`}
    >
      <div>
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <p className="text-xs font-bold tracking-[0.18em] text-orange-500 uppercase">
              Google Maps Workshop Locator
            </p>
            <h3 className={`mt-1 text-xl font-bold ${dark ? 'text-white' : 'text-slate-900'}`}>
              {placeLabel}
            </h3>
            <p className={`mt-1 text-xs ${dark ? 'text-slate-300' : 'text-slate-600'}`}>{address}</p>
          </div>
          <a
            href={directionsUrl}
            target="_blank"
            rel="noreferrer"
            className="inline-flex items-center gap-1.5 rounded-xl bg-orange-500 px-3.5 py-2 text-xs font-bold text-white transition hover:bg-orange-600"
          >
            <Navigation className="h-3.5 w-3.5" />
            Get Directions
            <ExternalLink className="h-3 w-3" />
          </a>
        </div>

        {apiKey ? (
          <div className="mt-5 overflow-hidden rounded-xl border border-slate-700/40">
            <iframe
              title="AutoCare Google Map"
              width="100%"
              height="240"
              loading="lazy"
              referrerPolicy="no-referrer-when-downgrade"
              src={`https://www.google.com/maps/embed/v1/place?key=${encodeURIComponent(
                apiKey,
              )}&q=${lat},${lng}`}
              className="border-0"
            />
          </div>
        ) : (
          <div
            className={`mt-5 flex h-52 flex-col items-center justify-center rounded-xl border p-5 text-center ${
              dark
                ? 'border-white/15 bg-[#111C3D] text-white'
                : 'border-slate-200 bg-slate-50 text-slate-800'
            }`}
          >
            <MapPin className="h-9 w-9 text-orange-500" />
            <p className="mt-2.5 text-sm font-bold">{address}</p>
            <p className={`mt-1 text-xs ${dark ? 'text-slate-300' : 'text-slate-500'}`}>
              Coordinates: {Number(lat).toFixed(4)}, {Number(lng).toFixed(4)}
            </p>
            <p className={`mt-2 max-w-xs text-[11px] ${dark ? 'text-slate-400' : 'text-slate-500'}`}>
              Live map embed activates automatically when <code>VITE_GOOGLE_MAPS_API_KEY</code> is
              configured. Direct Google Maps turn-by-turn directions work immediately.
            </p>
          </div>
        )}

        {showServiceLocations && serviceLocations.length > 0 && (
          <div className="mt-4 space-y-2">
            {serviceLocations.map((loc) => (
              <div
                key={loc.name}
                className={`flex flex-wrap items-center justify-between gap-2 rounded-xl border px-3 py-2 text-xs ${
                  dark
                    ? 'border-white/10 bg-white/5 text-slate-200'
                    : 'border-slate-200 bg-slate-50 text-slate-700'
                }`}
              >
                <div>
                  <span className="font-bold">{loc.name}</span>{' '}
                  <span className="text-orange-400">• {loc.type}</span>
                  <p className={dark ? 'text-slate-400' : 'text-slate-500'}>{loc.hours}</p>
                </div>
                <a
                  href={loc.directionsUrl}
                  target="_blank"
                  rel="noreferrer"
                  className="font-bold text-orange-500 hover:underline"
                >
                  Open Pin &rarr;
                </a>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}

export function CustomerLocationPicker({
  addressValue = '',
  latitudeValue = '',
  longitudeValue = '',
  onChange,
  label = 'Customer Pickup / Service Location (Optional)',
}) {
  const [geoMessage, setGeoMessage] = useState('');

  const handleUseCurrentGps = () => {
    setGeoMessage('');
    if (!navigator.geolocation) {
      setGeoMessage('Browser geolocation is unavailable. Enter coordinates or landmark below.');
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        const lat = Number(pos.coords.latitude.toFixed(6));
        const lng = Number(pos.coords.longitude.toFixed(6));
        onChange({
          address: addressValue || `GPS Pin (${lat}, ${lng})`,
          latitude: String(lat),
          longitude: String(lng),
        });
        setGeoMessage(`Location captured (${lat}, ${lng}).`);
      },
      () => {
        setGeoMessage('Location permission denied or unavailable. You can enter address/coordinates manually.');
      },
      { timeout: 6000 },
    );
  };

  const hasCoords =
    latitudeValue !== '' &&
    longitudeValue !== '' &&
    Number.isFinite(Number(latitudeValue)) &&
    Number.isFinite(Number(longitudeValue));

  return (
    <div className="space-y-3 rounded-xl border border-slate-200 bg-slate-50 p-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <span className="text-xs font-bold text-slate-800">{label}</span>
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={handleUseCurrentGps}
            className="inline-flex items-center gap-1 rounded-lg bg-[#0A1128] px-3 py-1.5 text-xs font-bold text-white hover:bg-orange-500"
          >
            <LocateFixed className="h-3.5 w-3.5" />
            Use Current GPS
          </button>
          <button
            type="button"
            onClick={() => {
              onChange({
                address: addressValue || 'Customer Pickup Pin (Workshop Vicinity)',
                latitude: String(workshopConfig.location.latitude),
                longitude: String(workshopConfig.location.longitude),
              });
              setGeoMessage('Sample Metro coordinates selected.');
            }}
            className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-100"
          >
            Use Metro Pin
          </button>
        </div>
      </div>

      <input
        type="text"
        value={addressValue}
        onChange={(e) =>
          onChange({ address: e.target.value, latitude: latitudeValue, longitude: longitudeValue })
        }
        placeholder="Street address or roadside landmark (e.g., Oak Ave & 5th St)"
        className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs"
      />

      <div className="grid gap-2 sm:grid-cols-2">
        <input
          type="number"
          step="any"
          min={-90}
          max={90}
          value={latitudeValue}
          onChange={(e) =>
            onChange({ address: addressValue, latitude: e.target.value, longitude: longitudeValue })
          }
          placeholder="Latitude (e.g. 37.7749)"
          className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs"
        />
        <input
          type="number"
          step="any"
          min={-180}
          max={180}
          value={longitudeValue}
          onChange={(e) =>
            onChange({ address: addressValue, latitude: latitudeValue, longitude: e.target.value })
          }
          placeholder="Longitude (e.g. -122.4194)"
          className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs"
        />
      </div>

      <div className="flex flex-wrap items-center justify-between gap-2 text-[11px] text-slate-600">
        <span>{geoMessage || 'Share coordinates so our team can locate your vehicle quickly.'}</span>
        {hasCoords && (
          <a
            href={`https://www.google.com/maps?q=${latitudeValue},${longitudeValue}`}
            target="_blank"
            rel="noreferrer"
            className="inline-flex items-center gap-1 font-bold text-orange-600 hover:underline"
          >
            Preview Pin on Google Maps <ExternalLink className="h-3 w-3" />
          </a>
        )}
      </div>
    </div>
  );
}
