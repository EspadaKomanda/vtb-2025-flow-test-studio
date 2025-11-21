import Navbar from '@/components/layout/Navbar';

export default function ProjectsLayout({ children }) {
  return (
    <>
      <Navbar />
      {children}
    </>
  );
}
