import { createContext } from 'react';

export const AuthContext = createContext(null);

export function getDashboardPathForRole(role) {
  switch (role) {
    case 'ADMIN':
      return '/admin';
    case 'MECHANIC':
      return '/mechanic';
    case 'CUSTOMER':
      return '/customer';
    default:
      return '/';
  }
}
