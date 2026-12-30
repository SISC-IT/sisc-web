import { useEffect } from 'react';
import './App.css';
import { Routes, Route } from 'react-router-dom';
import Layout from './components/Layout';
import Home from './pages/Home';
import Attendance from './pages/Attendance';
import Board from './pages/Board';
import DisclosureBoard from './pages/DisclosureBoard';
import BoardWrite from './pages/BoardWrite';
import PostDetail from './pages/PostDetail';
import StockGame from './pages/StockGame';
import Competition from './pages/Competition';
import BackTest from './pages/BackTest';
import Mypage from './pages/Mypage';
import AttendanceManage from './pages/AttendanceManage';
import Login from './pages/Login';
import SignUp from './pages/SignUp';
import QuantTradingDashboard from './pages/QuantTradingDashboard';
import AssetManagementAccounts from './pages/AssetManagementAccounts.jsx';
import BacktestResult from './pages/BacktestResult.jsx';
import AdminHome from './pages/AdminHome.jsx';
import AdminMemberApproval from './pages/AdminMemberApproval.jsx';
import AdminMemberManage from './pages/AdminMemberManage.jsx';
import AdminExcelUpload from './pages/AdminExcelUpload.jsx';
import AdminDashboard from './pages/AdminDashboard.jsx';
import AdminCompetition from './pages/AdminCompetition.jsx';
import AdminFeedback from './pages/AdminFeedback.jsx';
import AdminPublicPages from './pages/AdminPublicPages.jsx';
import AdminBoards from './pages/AdminBoards.jsx';

// import CheckInPage from './components/attendancemanage/qrmanagement/CheckInPage.jsx';
import QrRenderPage from './components/attendancemanage/qrmanagement/QrRenderPage.jsx';

import OAuthSuccess from './pages/OAuthSuccess.jsx';

import Main from './pages/external/Main.jsx';
import Intro from './pages/external/Intro.jsx';
import Leaders from './pages/external/Leaders.jsx';
import Portfolio from './pages/external/Portfolio.jsx';
import MonthlyReport from './pages/external/MonthlyReport.jsx';
import MonthlyReportDetail from './pages/external/MonthlyReportDetail.jsx';

import { ToastContainer } from 'react-toastify';
import 'react-toastify/dist/ReactToastify.css';

import ProtectedRoute from './components/protectedRoute.jsx';
import AdminRoute from './components/AdminRoute.jsx';

function App() {
  useEffect(() => {
    const setVh = () => {
      const vh = window.innerHeight * 0.01;
      document.documentElement.style.setProperty('--vh', `${vh}px`);
    };

    setVh();
    window.addEventListener('resize', setVh);

    return () => {
      window.removeEventListener('resize', setVh);
    };
  }, []);
  return (
    <>
      <Routes>
        {/* Public */}
        <Route path="/main" element={<Main />} />
        <Route path="/main/intro" element={<Intro />} />
        <Route path="/main/leaders" element={<Leaders />} />
        <Route path="/main/portfolio" element={<Portfolio />} />
        <Route path="/main/monthly-report" element={<MonthlyReport />} />
        <Route
          path="/main/monthly-report-detail"
          element={<MonthlyReportDetail />}
        />

        <Route path="/login" element={<Login />} />
        <Route path="/signup" element={<SignUp />} />
        <Route path="/oauth/success" element={<OAuthSuccess />} />

        {/* Protected */}
        <Route element={<ProtectedRoute />}>
          <Route element={<Layout />}>
            <Route path="/" element={<Home />} />
            <Route path="/attendance" element={<Attendance />} />
            <Route path="/attendance-manage" element={<AttendanceManage />} />
            <Route path="/board" element={<Board />} />
            <Route path="/board/disclosure" element={<DisclosureBoard />} />
            <Route path="/board/disclosures" element={<DisclosureBoard />} />
            <Route path="/board/:team" element={<Board />} />
            <Route path="/board/write" element={<BoardWrite />} />
            <Route path="/board/:team/write" element={<BoardWrite />} />
            <Route path="/board/:team/:postId" element={<PostDetail />} />
            <Route path="/board/:team/post/:postId" element={<PostDetail />} />
            <Route path="/quant-bot" element={<QuantTradingDashboard />} />
            <Route
              path="/asset-management/accounts"
              element={<AssetManagementAccounts />}
            />
            <Route path="/stock-game" element={<StockGame />} />
            <Route path="/competition" element={<Competition />} />
            <Route path="/backtest" element={<BackTest />} />
            <Route path="/backtest/result" element={<BacktestResult />} />
            <Route path="/mypage" element={<Mypage />} />
            <Route path="/attendance/admin/qr" element={<QrRenderPage />} />
            {/* <Route path="/attendance/check-in" element={<CheckInPage />} /> */}
          </Route>
          <Route element={<AdminRoute />}>
            <Route path="/admin" element={<AdminHome />} />
            <Route path="/admin/members" element={<AdminMemberManage />} />
            <Route
              path="/admin/members/approval"
              element={<AdminMemberApproval />}
            />
            <Route
              path="/admin/members/upload"
              element={<AdminExcelUpload />}
            />
            <Route path="/admin/dashboard" element={<AdminDashboard />} />
            <Route path="/admin/competition" element={<AdminCompetition />} />
            <Route path="/admin/feedbacks" element={<AdminFeedback />} />
            <Route path="/admin/public-pages" element={<AdminPublicPages />} />
          </Route>
          <Route element={<AdminRoute allowedRoles={['SYSTEM_ADMIN']} />}>
            <Route path="/admin/boards" element={<AdminBoards />} />
          </Route>
        </Route>
      </Routes>

      <ToastContainer
        position="top-center"
        autoClose={2000}
        hideProgressBar={false}
        pauseOnHover
        theme="light"
      />
    </>
  );
}

export default App;
