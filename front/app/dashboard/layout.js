import Navbar from '@/components/layout/Navbar';

export const metadata = {
  title: 'Dashboard - Flow Test Studio',
  description: 'API Testing Dashboard',
};

export default function DashboardLayout({ children }) {
  return (
    <>
      <Navbar />
      {children}
    </>
  );
}
