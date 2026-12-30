import { Link, NavLink, useLocation, useOutletContext } from 'react-router-dom';
import {
  Users,
  FileText,
  Calendar,
  Star,
  MessageSquare,
  Gamepad2,
  BarChart3,
  Home,
  Settings,
  Shield,
  Upload,
  Globe2,
  Trophy,
} from 'lucide-react';
import styles from './AdminSidebar.module.css';

const ROLE_BADGE_MAP = {
  SYSTEM_ADMIN: {
    label: '개발자',
    code: 'SYSTEM_ADMIN',
    pillClass: styles.rolePillSystemAdmin,
  },
  PRESIDENT: {
    label: '회장',
    code: 'PRESIDENT',
    pillClass: styles.rolePillPresident,
  },
  VICE_PRESIDENT: {
    label: '부회장',
    code: 'VICE_PRESIDENT',
    pillClass: styles.rolePillVicePresident,
  },
};

const adminMenuItems = [
  {
    category: '회원',
    items: [
      { label: '회원 관리', href: '/admin/members', icon: Users },
      { label: '가입 승인', href: '/admin/members/approval', icon: Shield },
      { label: '엑셀 업로드', href: '/admin/members/upload', icon: Upload },
    ],
  },
  {
    category: '콘텐츠',
    items: [
      {
        label: '게시판 관리',
        href: '/admin/boards',
        icon: FileText,
        roles: ['SYSTEM_ADMIN'],
        badge: '개발자',
      },
      { label: '공개 페이지 관리', href: '/admin/public-pages', icon: Globe2 },
      { label: '출석 관리', href: '/admin/attendance', icon: Calendar },
      { label: '포인트 관리', href: '/admin/points', icon: Star },
      { label: '수익률 대결', href: '/admin/competition', icon: Trophy },
      { label: '피드백 확인하기', href: '/admin/feedbacks', icon: MessageSquare },
    ],
  },
  {
    category: '시스템',
    items: [
      { label: '게임/툴 관리', href: '/admin/tools', icon: Gamepad2 },
      { label: '통계 대시보드', href: '/admin/dashboard', icon: BarChart3 },
    ],
  },
];

const AdminSidebar = () => {
  const { pathname } = useLocation();
  const outletContext = useOutletContext();
  const normalizedRole = String(outletContext?.userRole || '')
    .trim()
    .toUpperCase();
  const roleBadge = ROLE_BADGE_MAP[normalizedRole] || null;

  const visibleSections = adminMenuItems
    .map((section) => ({
      ...section,
      items: section.items.filter(
        (item) => !item.roles || item.roles.includes(normalizedRole)
      ),
    }))
    .filter((section) => section.items.length > 0);

  return (
    <aside className={styles.sidebar}>
      <div className={styles.logoSection}>
        <Link to="/admin" className={styles.logoLink}>
          <div className={styles.logoMark}>
            <span className={styles.logoMarkText}>S</span>
          </div>
          <span className={styles.logoText}>세종투자연구회</span>
        </Link>
      </div>

      {roleBadge && (
        <div className={styles.tabSection}>
          <div className={styles.roleBadgeCard}>
            <span className={`${styles.rolePill} ${roleBadge.pillClass}`}>
              {roleBadge.label}
            </span>
            <span className={styles.roleCode}>{roleBadge.code}</span>
          </div>
        </div>
      )}

      <nav className={styles.nav}>
        {visibleSections.map((section) => (
          <div key={section.category} className={styles.section}>
            <div className={styles.sectionTitleWrap}>
              <span className={styles.sectionTitle}>
                {section.category}
              </span>
            </div>
            <ul className={styles.menuList}>
              {section.items.map((item) => {
                const isActive = pathname === item.href;
                return (
                  <li key={item.href}>
                    <NavLink
                      to={item.href}
                      className={`${styles.menuLink} ${isActive ? styles.menuLinkActive : ''}`}
                    >
                      <item.icon size={16} />
                      <span>{item.label}</span>
                      {item.badge && (
                        <span className={styles.menuBadge}>{item.badge}</span>
                      )}
                    </NavLink>
                  </li>
                );
              })}
            </ul>
          </div>
        ))}
      </nav>

      <div className={styles.footer}>
        <Link
          to="/"
          className={styles.settingsLink}
        >
          <Home size={16} />
          홈페이지
        </Link>
        <Link
          to="/admin/settings"
          className={styles.settingsLink}
        >
          <Settings size={16} />
          설정
        </Link>
      </div>
    </aside>
  );
};

export default AdminSidebar;
