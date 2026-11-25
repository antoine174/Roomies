import { useEffect, useState } from "react";
import type { FormEvent } from "react";
import { getListings, listingsQueryString } from "../api/listing";
import { errorMessage } from "../api/client";
import type {
  GenderRestriction,
  ListingCardData,
  ListingQuery,
  ListingsResult,
  ListingType,
} from "../types/listings";
import "./testPages.css"

interface FilterFormState {
  areaId: string;
  type: ListingType | "";
  gender: Exclude<GenderRestriction, "ANY"> | "";
  minPrice: string;
  maxPrice: string;
  onlyAvailable: boolean;
  size: string;
}

const INITIAL_FILTERS: FilterFormState = {
  areaId: "",
  type: "",
  gender: "",
  minPrice: "",
  maxPrice: "",
  onlyAvailable: false,
  size: "12",
};

function ListingCard({ item }: { item: ListingCardData }) {
  const cover = item.coverUrl ?? item.thumbnailUrl ?? item.coverImageUrl ?? item.imageUrl;
  return (
    <div className="card">
      {cover ? (
        <img src={cover} alt={item.title ?? "listing"} />
      ) : (
        <div className="no-cover">No cover photo</div>
      )}
      <h4>{item.title}</h4>
      {item.price !== undefined && <p className="price">{item.price}</p>}
      <p>{[item.type, item.genderRestriction].filter(Boolean).join(" · ")}</p>
      {item.availableSpots !== undefined && (
        <p>{item.availableSpots} / {item.capacity} spots free</p>
      )}
      <details>
        <summary>Raw JSON</summary>
        <pre>{JSON.stringify(item, null, 2)}</pre>
      </details>
    </div>
  );
}

export default function ListingsTestPage() {
  const [filters, setFilters] = useState<FilterFormState>(INITIAL_FILTERS);
  const [data, setData] = useState<ListingsResult | null>(null);
  const [page, setPage] = useState<number>(0);
  const [error, setError] = useState<string>("");
  const [loading, setLoading] = useState<boolean>(false);
  const [requestPath, setRequestPath] = useState<string>("");

  function setFilter<K extends keyof FilterFormState>(name: K, value: FilterFormState[K]) {
    setFilters((prev) => ({ ...prev, [name]: value }));
  }

  async function load(targetPage = 0): Promise<void> {
    const query: ListingQuery = { ...filters, page: targetPage };
    setLoading(true);
    setError("");
    setRequestPath(`GET /listings${listingsQueryString(query)}`);
    try {
      setData(await getListings(query));
      setPage(targetPage);
    } catch (e) {
      setData(null);
      setError(errorMessage(e));
    } finally {
      setLoading(false);
    }
  }

  // eslint-disable-next-line react-hooks/exhaustive-deps
  useEffect(() => { void load(0); }, []);

  const pageInfo = data !== null && !Array.isArray(data) ? data : null;
  const items: ListingCardData[] = Array.isArray(data) ? data : data?.content ?? [];
  const totalPages = pageInfo?.totalPages ?? 1;
  const currentPage = pageInfo?.page ?? pageInfo?.number ?? page;

  function handleSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    void load(0);
  }

  return (
    <div className="test-page">
      <h2>Browse listings</h2>

      <form className="grid" onSubmit={handleSearch}>
        <label>
          Area id
          <input
            type="number"
            value={filters.areaId}
            onChange={(e) => setFilter("areaId", e.target.value)}
          />
        </label>
        <label>
          Type
          <select
            value={filters.type}
            onChange={(e) => setFilter("type", e.target.value as FilterFormState["type"])}
          >
            <option value="">All</option>
            <option>SHARED_ROOM</option>
            <option>PRIVATE_ROOM</option>
            <option>APARTMENT</option>
          </select>
        </label>
        <label>
          Gender
          <select
            value={filters.gender}
            onChange={(e) => setFilter("gender", e.target.value as FilterFormState["gender"])}
          >
            <option value="">All</option>
            <option>MALE</option>
            <option>FEMALE</option>
          </select>
        </label>
        <label>
          Min price
          <input
            type="number"
            value={filters.minPrice}
            onChange={(e) => setFilter("minPrice", e.target.value)}
          />
        </label>
        <label>
          Max price
          <input
            type="number"
            value={filters.maxPrice}
            onChange={(e) => setFilter("maxPrice", e.target.value)}
          />
        </label>
        <label>
          Page size
          <input
            type="number"
            min={1}
            max={50}
            value={filters.size}
            onChange={(e) => setFilter("size", e.target.value)}
          />
        </label>
        <label className="checkbox">
          <input
            type="checkbox"
            checked={filters.onlyAvailable}
            onChange={(e) => setFilter("onlyAvailable", e.target.checked)}
          />
          Only with free spots
        </label>
        <button type="submit" disabled={loading}>Search</button>
      </form>

      {requestPath && <code className="request">{requestPath}</code>}
      {error && <p className="error">{error}</p>}
      {loading && <p>Loading…</p>}

      {data && (
        <p>
          {pageInfo?.totalElements ?? items.length} result(s)
          {pageInfo?.totalPages ? ` — page ${currentPage + 1} of ${totalPages}` : ""}
        </p>
      )}

      <div className="cards">
        {items.map((item, i) => (
          <ListingCard key={item.id ?? i} item={item} />
        ))}
      </div>

      {pageInfo && totalPages > 1 && (
        <div className="pager">
          <button disabled={loading || currentPage === 0} onClick={() => void load(currentPage - 1)}>
            Previous
          </button>
          <button
            disabled={loading || currentPage + 1 >= totalPages}
            onClick={() => void load(currentPage + 1)}
          >
            Next
          </button>
        </div>
      )}
    </div>
  );
}