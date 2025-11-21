import Navbar from '@/components/layout/Navbar';

export default function RunsLayout({ children }) {
  return (
    <>
      <Navbar />
      {children}
    </>
  );
}
