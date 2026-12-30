import { useEffect, useState } from 'react';
import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { api } from '../utils/axios';

const DEFAULT_ADMIN_ROLES = [
  'PRESIDENT',
  'SYSTEM_ADMIN',
  'VICE_PRESIDENT',
];

const AdminRoute = ({ allowedRoles = DEFAULT_ADMIN_ROLES }) => {
  const [loading, setLoading] = useState(true);
  const [userRole, setUserRole] = useState('');
  const [redirectPath, setRedirectPath] = useState(null);
  const location = useLocation();

  useEffect(() => {
    let isMounted = true;

    const checkAdmin = async () => {
      try {
        const { data } = await api.get('/api/user/details');
        if (!isMounted) return;
        const normalizedRole = String(data?.role || '').trim().toUpperCase();
        setUserRole(normalizedRole);
        setRedirectPath(null);
      } catch (error) {
        if (!isMounted) return;
        setUserRole('');
        const returnUrl = encodeURIComponent(
          location.pathname + location.search
        );
        setRedirectPath(
          error?.status === 401 ? `/login?returnUrl=${returnUrl}` : '/'
        );
      } finally {
        if (isMounted) {
          setLoading(false);
        }
      }
    };

    checkAdmin();

    return () => {
      isMounted = false;
    };
  }, [location.pathname, location.search]);

  if (loading) return <div>로딩 중...</div>;
  if (redirectPath) return <Navigate to={redirectPath} replace />;
  if (!allowedRoles.includes(userRole)) {
    const fallbackPath = DEFAULT_ADMIN_ROLES.includes(userRole)
      ? '/admin'
      : '/';
    return <Navigate to={fallbackPath} replace />;
  }

  return <Outlet context={{ userRole }} />;
};

export default AdminRoute;
