import { useState } from "react";
import type { FormEvent } from "react";
import { createListing, uploadListingMedia } from "../api/listing";
import { errorMessage } from "../api/client";
import type {
  CreateListingPayload,
  GenderRestriction,
  ListingType,
} from "../types/listings";
import "./testPages.css";

interface ListingFormState {
  title: string;
  longitude: string;
  latitude: string;
  price: string;
  capacity: string;
  availableSpots: string;
  beds: string;
  areaId: string;
  availableFrom: string;
  addressDetails: string;
  rentalTerms: string;
  type: ListingType;
  genderRestriction: GenderRestriction;
}

type TextFieldName = Exclude<keyof ListingFormState, "type" | "genderRestriction">;

interface UploadRow {
  name: string;
  status: "waiting" | "uploading" | "saving" | "done" | "error";
  progress: number;
  error?: string;
}

const INITIAL_FORM: ListingFormState = {
  title: "Room in Smouha",
  longitude: "29.9187",
  latitude: "31.2001",
  price: "3500",
  capacity: "3",
  availableSpots: "1",
  beds: "2",
  areaId: "1", // must be an existing row in the area table
  availableFrom: "",
  addressDetails: "Building 4, floor 2",
  rentalTerms: "No smoking",
  type: "SHARED_ROOM",
  genderRestriction: "ANY",
};

const TEXT_FIELDS: ReadonlyArray<readonly [TextFieldName, string, string]> = [
  ["title", "Title", "text"],
  ["longitude", "Longitude", "number"],
  ["latitude", "Latitude", "number"],
  ["price", "Price", "number"],
  ["capacity", "Capacity", "number"],
  ["availableSpots", "Available spots", "number"],
  ["beds", "Beds", "number"],
  ["areaId", "Area id", "number"],
  ["availableFrom", "Available from", "date"],
  ["addressDetails", "Address details", "text"],
  ["rentalTerms", "Rental terms", "text"],
];

function buildPayload(f: ListingFormState): CreateListingPayload {
  const num = (v: string): number | null => (v === "" ? null : Number(v));
  return {
    title: f.title,
    longitude: num(f.longitude),
    latitude: num(f.latitude),
    rentalTerms: f.rentalTerms || null,
    addressDetails: f.addressDetails || null,
    areaId: num(f.areaId),
    price: num(f.price),
    capacity: num(f.capacity),
    beds: num(f.beds),
    availableSpots: num(f.availableSpots),
    availableFrom: f.availableFrom || null,
    type: f.type,
    genderRestriction: f.genderRestriction,
  };
}

export default function UploadListingTestPage() {
  const [token, setToken] = useState<string>("");
  const [form, setForm] = useState<ListingFormState>(INITIAL_FORM);
  const [listingId, setListingId] = useState<string>("");
  const [files, setFiles] = useState<File[]>([]);
  const [rows, setRows] = useState<UploadRow[]>([]);
  const [message, setMessage] = useState<string>("");
  const [busy, setBusy] = useState<boolean>(false);

  function setField<K extends keyof ListingFormState>(name: K, value: ListingFormState[K]) {
    setForm((prev) => ({ ...prev, [name]: value }));
  }

  function updateRow(index: number, patch: Partial<UploadRow>) {
    setRows((prev) => prev.map((row, i) => (i === index ? { ...row, ...patch } : row)));
  }

  async function handleCreate(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    setMessage("");
    try {
      const created = await createListing(buildPayload(form), token || undefined);
      setListingId(String(created.id));
      setMessage(`Listing created: id ${created.id}, status ${created.status}`);
    } catch (error) {
      setMessage(`Create failed: ${errorMessage(error)}`);
    } finally {
      setBusy(false);
    }
  }

  async function handleUpload() {
    if (!listingId) {
      setMessage("Enter or create a listing id first");
      return;
    }
    if (files.length === 0) {
      setMessage("Choose at least one file");
      return;
    }
    setMessage("");
    setBusy(true);
    setRows(files.map((file) => ({ name: file.name, status: "waiting", progress: 0 })));

    // one at a time: the backend makes the first image the cover, so order matters
    for (let i = 0; i < files.length; i++) {
      updateRow(i, { status: "uploading" });
      try {
        await uploadListingMedia(listingId, files[i], {
          token: token || undefined,
          onProgress: (progress) => updateRow(i, { progress }),
          onSaving: () => updateRow(i, { status: "saving", progress: 100 }),
        });
        updateRow(i, { status: "done", progress: 100 });
      } catch (error) {
        updateRow(i, { status: "error", error: errorMessage(error) });
      }
    }
    setBusy(false);
  }

  return (
    <div className="test-page">
      <h2>Upload listing</h2>

      <section>
        <h3>0. Auth (optional)</h3>
        <label>
          Bearer token
          <input
            value={token}
            onChange={(e) => setToken(e.target.value)}
            placeholder="leave empty if your dev backend needs none"
          />
        </label>
      </section>

      <section>
        <h3>1. Create a listing</h3>
        <form onSubmit={handleCreate} className="grid">
          {TEXT_FIELDS.map(([name, label, type]) => (
            <label key={name}>
              {label}
              <input
                type={type}
                step={type === "number" ? "any" : undefined}
                value={form[name]}
                onChange={(e) => setField(name, e.target.value)}
              />
            </label>
          ))}
          <label>
            Type
            <select
              value={form.type}
              onChange={(e) => setField("type", e.target.value as ListingType)}
            >
              <option>SHARED_ROOM</option>
              <option>PRIVATE_ROOM</option>
              <option>APARTMENT</option>
            </select>
          </label>
          <label>
            Gender restriction
            <select
              value={form.genderRestriction}
              onChange={(e) => setField("genderRestriction", e.target.value as GenderRestriction)}
            >
              <option>ANY</option>
              <option>MALE</option>
              <option>FEMALE</option>
            </select>
          </label>
          <button type="submit" disabled={busy}>Create listing</button>
        </form>
      </section>

      <section>
        <h3>2. Upload photos / videos</h3>
        <label>
          Listing id (filled automatically after step 1, or type an existing one)
          <input value={listingId} onChange={(e) => setListingId(e.target.value)} />
        </label>
        <label>
          Files (images up to 10MB, videos up to 100MB)
          <input
            type="file"
            multiple
            accept="image/*,video/*"
            onChange={(e) => setFiles(Array.from(e.target.files ?? []))}
          />
        </label>
        <button onClick={handleUpload} disabled={busy}>
          Upload {files.length} file(s)
        </button>

        <ul className="upload-rows">
          {rows.map((row, i) => (
            <li key={i}>
              <strong>{row.name}</strong> — {row.status}
              <progress value={row.progress} max={100} />
              {row.error && <div className="error">{row.error}</div>}
            </li>
          ))}
        </ul>
      </section>

      {message && <p className="message">{message}</p>}
    </div>
  );
}