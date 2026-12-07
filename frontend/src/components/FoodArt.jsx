import { useEffect, useState } from 'react';

export default function FoodArt({ emoji, accent, imageUrl, fallbackImage, className = '', alt = '' }) {
  const [failedUrl, setFailedUrl] = useState(null);
  useEffect(() => setFailedUrl(null), [imageUrl]);

  const src = imageUrl && failedUrl !== imageUrl ? imageUrl : (fallbackImage && failedUrl !== fallbackImage ? fallbackImage : null);
  if (src) {
    return <img className={`art-img ${className}`} src={src} alt={alt} loading="lazy" onError={() => setFailedUrl(src)} />;
  }
  return <div className={`art ${className}`} style={{ '--accent': accent || '#C2410C' }} aria-hidden="true"><span className="art-emoji">{emoji}</span></div>;
}
