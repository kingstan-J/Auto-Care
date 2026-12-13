import heroWorkshopImg from '../assets/images/hero-workshop.jpg';
import serviceEngineImg from '../assets/images/service-engine.jpg';
import serviceDetailingImg from '../assets/images/service-detailing.jpg';
import serviceWeldingImg from '../assets/images/service-welding.jpg';
import serviceAlignmentImg from '../assets/images/service-alignment.jpg';
import partsShowcaseImg from '../assets/images/parts-showcase.jpg';

/**
 * TEMPORARY DEVELOPMENT PREVIEW DATA (Phase 2 Frontend Only)
 * Strictly separated from real API data in src/services/*.
 * Replaced automatically when backend REST endpoints return live MongoDB records.
 */

export const WORKSHOP_MEDIA = {
  heroWorkshop: heroWorkshopImg,
  serviceEngine: serviceEngineImg,
  serviceDetailing: serviceDetailingImg,
  serviceWelding: serviceWeldingImg,
  serviceAlignment: serviceAlignmentImg,
  partsShowcase: partsShowcaseImg,
};

export const PREVIEW_SERVICE_CATEGORIES = [
  {
    id: 'svc-mechanical-engine',
    slug: 'mechanical-and-engine-repairs',
    name: 'Mechanical and Engine Repairs',
    shortTag: 'Diagnostics & Powertrain',
    startingPrice: 2499,
    estimatedDuration: '2 – 6 hrs',
    image: serviceEngineImg,
    summary:
      'Computerized OBD-II diagnostics, timing belt & chain replacement, brake overhauls, clutch repair, and full engine rebuilds.',
    services: [
      { name: 'Full Engine Diagnostic & Tune-Up', startingPrice: 2499, duration: '90 mins' },
      { name: 'Timing Belt & Water Pump Service', startingPrice: 9500, duration: '4 hrs' },
      { name: 'Brake Pad & Rotor Replacement', startingPrice: 4499, duration: '2 hrs' },
      { name: 'Suspension & Steering Overhaul', startingPrice: 6999, duration: '3.5 hrs' },
    ],
    highlights: [
      'OEM-grade diagnostic telemetry before any teardown',
      'Assigned to dedicated powertrain specialist mechanics',
      'Step-by-step live job card status updates for customers',
    ],
  },
  {
    id: 'svc-washing-detailing',
    slug: 'car-washing-and-detailing',
    name: 'Car Washing and Detailing',
    shortTag: 'Interior & Ceramic Care',
    startingPrice: 1499,
    estimatedDuration: '1.5 – 5 hrs',
    image: serviceDetailingImg,
    summary:
      'pH-neutral snow foam wash, clay bar decontamination, multi-stage machine polishing, deep interior steam sanitization, and ceramic protection.',
    services: [
      { name: 'Executive Foam Wash & Interior Vacuum', startingPrice: 1499, duration: '1.5 hrs' },
      { name: 'Full Interior Deep Steam & Leather Conditioning', startingPrice: 3499, duration: '3 hrs' },
      { name: '2-Stage Paint Correction & Gloss Polish', startingPrice: 6999, duration: '5 hrs' },
      { name: 'Ceramic Shield Paint Protection', startingPrice: 14999, duration: '1 day' },
    ],
    highlights: [
      'Scratch-free two-bucket & deionized rinse workflow',
      'Dedicated indoor LED-lit detailing bay',
      'Safe matte, clear-coat, and leather-specific products',
    ],
  },
  {
    id: 'svc-welding-fabrication',
    slug: 'welding-and-fabrication',
    name: 'Welding and Fabrication',
    shortTag: 'TIG / MIG Structural Work',
    startingPrice: 2999,
    estimatedDuration: '2 – 5 hrs',
    image: serviceWeldingImg,
    summary:
      'Precision TIG and MIG welding for stainless exhaust systems, chassis rust patching, subframe mounts, and custom bracket fabrication.',
    services: [
      { name: 'Exhaust Pipe & Muffler TIG Repair', startingPrice: 2999, duration: '2 hrs' },
      { name: 'Underbody Rust Cut-Out & Plate Welding', startingPrice: 5499, duration: '4 hrs' },
      { name: 'Custom Bracket & Mount Fabrication', startingPrice: 3999, duration: '2.5 hrs' },
      { name: 'Catalytic & Flange Weld Assembly', startingPrice: 3499, duration: '2 hrs' },
    ],
    highlights: [
      'Certified TIG/MIG specialists for steel and aluminum',
      'Anti-corrosion seam sealing after every structural weld',
      'Precision fitment checks prior to road release',
    ],
  },
  {
    id: 'svc-car-painting',
    slug: 'car-painting',
    name: 'Car Painting',
    shortTag: 'Booth Refinishing & Color Match',
    startingPrice: 5499,
    estimatedDuration: '1 – 3 days',
    image: heroWorkshopImg,
    summary:
      'Spectrophotometer color matching, dust-free spray booth panel refinishing, clear-coat blending, and bumper scuff restoration.',
    services: [
      { name: 'Bumper Scuff & Corner Respray', startingPrice: 5499, duration: '1 day' },
      { name: 'Single Panel OEM Color Match Paint', startingPrice: 7999, duration: '1.5 days' },
      { name: 'Scratch & Clear-Coat Spot Blend', startingPrice: 4499, duration: '6 hrs' },
      { name: 'Full Vehicle Exterior Respray', startingPrice: 49999, duration: '4–5 days' },
    ],
    highlights: [
      'Digital spectrophotometer tint matching',
      'Baked clear-coat finish in filtered booth environment',
      'Wet-sanded and machine-buffed final inspection',
    ],
  },
  {
    id: 'svc-body-alignment',
    slug: 'car-body-alignment',
    name: 'Car Body Alignment',
    shortTag: 'Frame & Panel Geometry',
    startingPrice: 4999,
    estimatedDuration: '3 – 8 hrs',
    image: serviceAlignmentImg,
    summary:
      'Laser-measured unibody & chassis straightening, door/hood panel gap calibration, and post-collision structural geometry restoration.',
    services: [
      { name: 'Laser Chassis Geometry Inspection', startingPrice: 2499, duration: '1 hr' },
      { name: 'Door, Fender & Hood Gap Alignment', startingPrice: 4999, duration: '3 hrs' },
      { name: 'Frame & Crossmember Pull Correction', startingPrice: 12999, duration: '1 day' },
      { name: 'Post-Impact Structural Safety Audit', startingPrice: 3499, duration: '2 hrs' },
    ],
    highlights: [
      'Millimeter-accurate factory reference point verification',
      'Preserves suspension pickup geometry and tyre wear',
      'Documented before/after measurement report',
    ],
  },
  {
    id: 'svc-wheel-tyre-alignment',
    slug: 'wheel-and-tyre-alignment',
    name: 'Wheel and Tyre Alignment',
    shortTag: '4-Wheel Laser Calibration',
    startingPrice: 1999,
    estimatedDuration: '1 – 2 hrs',
    image: serviceAlignmentImg,
    summary:
      '3D four-wheel camber, caster, and toe calibration, digital road-force wheel balancing, tyre rotation, and steering angle reset.',
    services: [
      { name: '4-Wheel 3D Laser Alignment', startingPrice: 1999, duration: '1 hr' },
      { name: 'Wheel Balancing & Rotation (Set of 4)', startingPrice: 1499, duration: '1 hr' },
      { name: 'TPMS Sensor Programming & Calibration', startingPrice: 1299, duration: '45 mins' },
      { name: 'Tyre Replacement & Valve Service', startingPrice: 999, duration: '45 mins' },
    ],
    highlights: [
      'Eliminates steering pull and uneven shoulder wear',
      'Includes steering angle sensor zeroing for ADAS vehicles',
      'Printed alignment readout before and after adjustment',
    ],
  },
  {
    id: 'svc-electrical-ac',
    slug: 'electrical-and-ac-services',
    name: 'Electrical and AC Services',
    shortTag: 'Climate, Battery & ECU',
    startingPrice: 2199,
    estimatedDuration: '1.5 – 4 hrs',
    image: serviceEngineImg,
    summary:
      'AC refrigerant recovery & recharge, compressor & condenser diagnostics, alternator/starter repair, battery testing, and wiring fault tracing.',
    services: [
      { name: 'AC Performance Check & Refrigerant Recharge', startingPrice: 2199, duration: '1.5 hrs' },
      { name: 'Battery, Alternator & Charging Load Test', startingPrice: 1299, duration: '45 mins' },
      { name: 'Wiring Harness & Sensor Fault Tracing', startingPrice: 2999, duration: '2 hrs' },
      { name: 'AC Compressor & Evaporator Service', startingPrice: 8999, duration: '4 hrs' },
    ],
    highlights: [
      'UV dye leak detection and vacuum pressure testing',
      'Oscilloscope-assisted CAN-bus & electrical diagnostics',
      'Cabin air filter & antibacterial evaporator treatment',
    ],
  },
];

export const PREVIEW_SPARE_PARTS = [
  {
    id: 'part-brake-rotor-set',
    sku: 'AC-BRK-402',
    name: 'Ventilated Front Brake Rotor & Ceramic Pad Kit',
    category: 'Braking System',
    brand: 'AutoCare Workshop OEM Spec',
    price: 9500,
    stock: 14,
    compatibility: 'Mid-size Sedans & Crossovers (2018–2025)',
    image: partsShowcaseImg,
    summary:
      'Precision-balanced high-carbon ventilated rotors paired with low-dust ceramic brake pads for quiet, fade-resistant stopping power.',
    specs: {
      Material: 'High-Carbon Cast Iron + Ceramic Compound',
      Position: 'Front Axle (Left & Right Pair)',
      Warranty: '12 Months Workshop Part Warranty',
      Supplier: 'AutoCare Official Workshop Inventory',
    },
  },
  {
    id: 'part-synthetic-filter-kit',
    sku: 'AC-ENG-118',
    name: 'Full-Flow Engine Oil Filter & Drain Seal Kit',
    category: 'Engine & Filtration',
    brand: 'AutoCare Workshop OEM Spec',
    price: 1299,
    stock: 42,
    compatibility: '4-Cyl & V6 Petrol / Diesel Engines',
    image: partsShowcaseImg,
    summary:
      'Pleated synthetic-blend filter media engineered for extended oil intervals and high cold-start flow protection.',
    specs: {
      Filtration: '99% @ 20 Microns',
      Includes: 'Filter Cartridge, O-Rings & Crush Washer',
      Warranty: '6 Months Workshop Part Warranty',
      Supplier: 'AutoCare Official Workshop Inventory',
    },
  },
  {
    id: 'part-iridium-spark-plugs',
    sku: 'AC-IGN-204',
    name: 'Laser Iridium Spark Plug Set (Pack of 4)',
    category: 'Ignition & Electrical',
    brand: 'AutoCare Workshop OEM Spec',
    price: 3200,
    stock: 26,
    compatibility: 'Direct-Injection & Turbo Petrol Engines',
    image: serviceEngineImg,
    summary:
      'Fine-wire iridium center electrodes deliver consistent ignition spark, smoother idle, and improved fuel efficiency.',
    specs: {
      Electrode: '0.6mm Laser-Welded Iridium Tip',
      Gap: 'Pre-Gapped Factory Spec',
      Quantity: 'Set of 4 Plugs',
      Supplier: 'AutoCare Official Workshop Inventory',
    },
  },
  {
    id: 'part-cabin-ac-filter',
    sku: 'AC-CLM-309',
    name: 'Activated Carbon Cabin Air Filter',
    category: 'AC & Climate',
    brand: 'AutoCare Workshop OEM Spec',
    price: 1499,
    stock: 31,
    compatibility: 'Universal Sedan & SUV Fitment (Check VIN)',
    image: serviceDetailingImg,
    summary:
      'Multi-layer HEPA-grade particulate and activated carbon layer traps fine dust, exhaust odors, and pollen.',
    specs: {
      Layers: '3-Stage Electrostatic + Carbon',
      Dimensions: 'OEM Direct Drop-In',
      Interval: 'Every 15,000 km or 12 Months',
      Supplier: 'AutoCare Official Workshop Inventory',
    },
  },
];

export const PREVIEW_USED_CARS = [
  {
    id: 'car-2021-civic-touring',
    title: '2021 Honda Civic Touring Sedan',
    make: 'Honda',
    model: 'Civic Touring',
    year: 2021,
    price: 1150000,
    mileageKm: 38200,
    fuelType: 'Petrol',
    transmission: 'CVT Automatic',
    color: 'Midnight Navy Metallic',
    inspectionStatus: 'Workshop Inspection Eligible',
    sellerType: 'Registered Customer Listing',
    image: serviceDetailingImg,
    summary:
      'Single-owner touring sedan with full service logs, clean interior, and digital cockpit. Available for AutoCare pre-purchase workshop inspection.',
    features: [
      '1.5L Turbocharged 4-Cylinder',
      'Adaptive Cruise & Lane Keep Assist',
      'Leather Heated Seats & Sunroof',
      'Clean Title — Customer Verified Listing',
    ],
  },
  {
    id: 'car-2020-rav4-xle',
    title: '2020 Toyota RAV4 XLE AWD',
    make: 'Toyota',
    model: 'RAV4 XLE',
    year: 2020,
    price: 1890000,
    mileageKm: 51400,
    fuelType: 'Hybrid Petrol',
    transmission: 'eCVT Automatic',
    color: 'Graphite Slate',
    inspectionStatus: 'Workshop Inspection Eligible',
    sellerType: 'Registered Customer Listing',
    image: heroWorkshopImg,
    summary:
      'Well-maintained all-wheel-drive hybrid SUV with fresh tyre alignment and documented highway mileage.',
    features: [
      '2.5L Hybrid AWD Powertrain',
      'Dual-Zone Climate Control',
      'Power Tailgate & Blind-Spot Monitor',
      'Eligible for 120-Point Workshop Inspection',
    ],
  },
  {
    id: 'car-2019-mazda3-gt',
    title: '2019 Mazda 3 GT Hatchback',
    make: 'Mazda',
    model: 'Mazda 3 GT',
    year: 2019,
    price: 980000,
    mileageKm: 62500,
    fuelType: 'Petrol',
    transmission: '6-Speed Automatic',
    color: 'Deep Crystal Blue',
    inspectionStatus: 'Workshop Inspection Eligible',
    sellerType: 'Registered Customer Listing',
    image: serviceAlignmentImg,
    summary:
      'Driver-focused hatchback with responsive chassis dynamics, premium audio, and clean body panels.',
    features: [
      '2.5L Skyactiv-G Engine',
      'Heads-Up Display & Bose Audio',
      'LED Adaptive Headlights',
      'Direct Customer-to-Buyer Marketplace Listing',
    ],
  },
];
