import apiClient, { resolveMediaUrl } from './apiClient';
import { PREVIEW_SERVICE_CATEGORIES, WORKSHOP_MEDIA } from '../data/devPreviewData';

const fallbackImages = [
  WORKSHOP_MEDIA.serviceEngine,
  WORKSHOP_MEDIA.serviceDetailing,
  WORKSHOP_MEDIA.serviceWelding,
  WORKSHOP_MEDIA.heroWorkshop,
  WORKSHOP_MEDIA.serviceAlignment,
];

function mapDepartmentsAndServicesToCategories(departments, services) {
  return departments.map((dept, index) => {
    const deptServices = services.filter((s) => s.departmentId === dept.id);
    const minPrice = deptServices.reduce(
      (min, s) => (Number(s.basePrice) < min ? Number(s.basePrice) : min),
      deptServices.length > 0 ? Number(deptServices[0].basePrice) : 0
    );
    const minDuration = deptServices.reduce(
      (min, s) => (s.estimatedDurationMinutes < min ? s.estimatedDurationMinutes : min),
      deptServices.length > 0 ? deptServices[0].estimatedDurationMinutes : 60
    );
    const maxDuration = deptServices.reduce(
      (max, s) => (s.estimatedDurationMinutes > max ? s.estimatedDurationMinutes : max),
      deptServices.length > 0 ? deptServices[0].estimatedDurationMinutes : 120
    );

    const previewMatch = PREVIEW_SERVICE_CATEGORIES.find((p) => p.slug === dept.slug);
    const image = dept.imageUrl
      ? resolveMediaUrl(dept.imageUrl)
      : previewMatch?.image || fallbackImages[index % fallbackImages.length];

    return {
      id: dept.id,
      slug: dept.slug,
      name: dept.name,
      shortTag: `${deptServices.length} Service${deptServices.length === 1 ? '' : 's'}`,
      startingPrice: minPrice,
      estimatedDuration:
        minDuration === maxDuration
          ? `${minDuration} mins`
          : `${minDuration} – ${maxDuration} mins`,
      image,
      summary: dept.description || previewMatch?.summary || '',
      services: deptServices.map((s) => ({
        id: s.id,
        name: s.name,
        description: s.description,
        startingPrice: Number(s.basePrice),
        duration: `${s.estimatedDurationMinutes} mins`,
        imageUrl: s.imageUrl ? resolveMediaUrl(s.imageUrl) : null,
      })),
      highlights: previewMatch?.highlights || [
        'Performed by specialist workshop mechanics',
        'Live job card progress tracking',
      ],
    };
  });
}

export async function fetchServiceCategories() {
  try {
    const [deptRes, svcRes] = await Promise.all([
      apiClient.get('/departments'),
      apiClient.get('/services'),
    ]);
    const departments = Array.isArray(deptRes.data?.data) ? deptRes.data.data : [];
    const services = Array.isArray(svcRes.data?.data) ? svcRes.data.data : [];
    if (departments.length === 0) {
      return { items: [], source: 'api', error: null };
    }
    return {
      items: mapDepartmentsAndServicesToCategories(departments, services),
      source: 'api',
      error: null,
    };
  } catch (err) {
    const status = err?.response?.status;
    if (!err?.response || status === 404 || status === 401) {
      return {
        items: PREVIEW_SERVICE_CATEGORIES,
        source: 'preview',
        error: null,
      };
    }
    return {
      items: [],
      source: 'api',
      error: err?.response?.data?.message || 'Unable to load workshop services right now.',
    };
  }
}

export async function fetchServiceCategoryBySlug(slug) {
  const result = await fetchServiceCategories();
  if (result.error) {
    return { item: null, source: result.source, error: result.error };
  }
  const match = result.items.find((cat) => cat.slug === slug) || null;
  return {
    item: match,
    source: result.source,
    error: match ? null : 'Service category not found.',
  };
}
