import Navbar from '@/components/layout/Navbar';

export default function SettingsLayout({ children }) {
  return (
    <>
      <Navbar />
      {children}
    </>
  );
}
