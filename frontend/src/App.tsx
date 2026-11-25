import { useState } from "react";
import UploadListingPage from "./pages/UploadListingPage";
import ListingsPage from "./pages/ListingPage";

type Tab = "upload" | "browse";

export default function App() {
  const [tab, setTab] = useState<Tab>("upload");
  return (
    <div>
      <nav className="tabs">
        <button className={tab === "upload" ? "active" : ""} onClick={() => setTab("upload")}>
          Upload listing
        </button>
        <button className={tab === "browse" ? "active" : ""} onClick={() => setTab("browse")}>
          Browse listings
        </button>
      </nav>
      {tab === "upload" ? <UploadListingPage /> : <ListingsPage />}
    </div>
  );
}