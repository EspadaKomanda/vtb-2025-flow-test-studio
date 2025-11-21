import Navbar from '@/components/layout/Navbar';

export default function ScenariosLayout({ children }) {
  return (
    <>
      <Navbar />
      {children}
    </>
  );
}
