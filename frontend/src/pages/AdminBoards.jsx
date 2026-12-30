import AdminHeader from '../components/AdminHome/AdminHeader';
import AdminSidebar from '../components/AdminHome/AdminSidebar';
import AdminBoardManage from '../components/AdminBoards/AdminBoardManage';
import styles from './AdminBoards.module.css';

const AdminBoards = () => {
  return (
    <div className={styles.layout}>
      <AdminSidebar />

      <div className={styles.mainArea}>
        <AdminHeader title="게시판 관리" />
        <div className={styles.contentArea}>
          <AdminBoardManage />
        </div>
      </div>
    </div>
  );
};

export default AdminBoards;
