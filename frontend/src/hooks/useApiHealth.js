import { useEffect, useState } from 'react';
import { fetchBackendHealth } from '../services/healthService';

export function useApiHealth() {
  const [status, setStatus] = useState('checking');
  const [details, setDetails] = useState(null);

  useEffect(() => {
    let active = true;

    fetchBackendHealth()
      .then((payload) => {
        if (!active) return;
        setStatus('online');
        setDetails(payload?.data || null);
      })
      .catch(() => {
        if (!active) return;
        setStatus('offline');
      });

    return () => {
      active = false;
    };
  }, []);

  return { status, details };
}
