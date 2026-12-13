const parsedLat = Number(import.meta.env.VITE_WORKSHOP_LAT);
const parsedLng = Number(import.meta.env.VITE_WORKSHOP_LNG);
const latitude = Number.isFinite(parsedLat) && import.meta.env.VITE_WORKSHOP_LAT ? parsedLat : 37.7749;
const longitude = Number.isFinite(parsedLng) && import.meta.env.VITE_WORKSHOP_LNG ? parsedLng : -122.4194;

export const workshopConfig = {
  name: import.meta.env.VITE_APP_NAME || 'AutoCare',
  legalTitle: `${import.meta.env.VITE_APP_NAME || 'AutoCare'} Automotive Workshop & Marketplace`,
  tagline: 'Precision Mechanical Care, Genuine Workshop Parts & Trusted Vehicle Marketplace',
  isPlaceholderDetails: !import.meta.env.VITE_WORKSHOP_ADDRESS_1,
  placeholderNotice:
    'Workshop address, phone, and map coordinates can be customized via environment variables.',
  contact: {
    phone: import.meta.env.VITE_WORKSHOP_PHONE || '+1 (555) 014-8820',
    email: import.meta.env.VITE_WORKSHOP_EMAIL || 'service@autocare-workshop.example',
    addressLine1: import.meta.env.VITE_WORKSHOP_ADDRESS_1 || '420 Precision Drive, Motor District',
    addressLine2: import.meta.env.VITE_WORKSHOP_ADDRESS_2 || 'Bay 1–12, Industrial Park',
    cityRegion: import.meta.env.VITE_WORKSHOP_CITY || 'Springfield, Metro Area 40012',
    hoursWeekday: 'Mon – Sat: 8:00 AM – 7:00 PM',
    hoursWeekend: 'Sunday: Closed (Emergency Drop-Off by Appointment)',
  },
  location: {
    landmark: 'Near Central Motorway Exit 14',
    mapEmbedLabel: import.meta.env.VITE_WORKSHOP_PLACE_LABEL || 'AutoCare Main Service Workshop',
    latitude,
    longitude,
    coordinates: `${latitude.toFixed(4)}° N, ${Math.abs(longitude).toFixed(4)}° ${longitude >= 0 ? 'E' : 'W'}`,
    directionsUrl: `https://www.google.com/maps/dir/?api=1&destination=${latitude},${longitude}`,
    googleMapsApiKey: import.meta.env.VITE_GOOGLE_MAPS_API_KEY || '',
  },
  social: [
    { label: 'Instagram', href: '#instagram', handle: '@autocare.workshop' },
    { label: 'Facebook', href: '#facebook', handle: 'AutoCare Workshop' },
    { label: 'YouTube', href: '#youtube', handle: 'AutoCare Garage' },
  ],
};
