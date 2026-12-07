// Visual-only offline cards mirror the sample catalogue seeded by the backend.
// Live API records always replace these previews when the service is available.
export const previewRestaurants = [
  { name: 'Dum Biryani House', cuisines: ['Biryani', 'North Indian'], rating: 4.5, deliveryMins: 38, costForTwo: 550, area: 'Old Town', pureVeg: false, emoji: '🍚', accent: '#b45309', imageUrl: '/images/featured-biryani.jpg', preview: true },
  { name: 'The Burger Lab', cuisines: ['Burgers', 'Fast Food'], rating: 4.2, deliveryMins: 24, costForTwo: 450, area: 'Tech Park', pureVeg: false, emoji: '🍔', accent: '#b91c1c', imageUrl: '/images/featured-burger.jpg', preview: true },
  { name: 'Dough & Co. Pizzeria', cuisines: ['Pizza', 'Italian'], rating: 4.3, deliveryMins: 28, costForTwo: 700, area: 'Riverside', pureVeg: false, emoji: '🍕', accent: '#be123c', imageUrl: '/images/featured-pizza.jpg', preview: true },
  { name: 'Dosa Republic', cuisines: ['South Indian'], rating: 4.6, deliveryMins: 22, costForTwo: 350, area: 'Riverside', pureVeg: true, emoji: '🥞', accent: '#15803d', imageUrl: '/images/featured-dosa.jpg', preview: true },
  { name: 'Spice Route Kitchen', cuisines: ['North Indian', 'Biryani'], rating: 4.4, deliveryMins: 32, costForTwo: 600, area: 'Central Market', pureVeg: false, emoji: '🍛', accent: '#c2410c', imageUrl: '/images/menu/butter-chicken.jpg', preview: true },
  { name: 'Tokyo Bowl', cuisines: ['Asian', 'Chinese'], rating: 4.4, deliveryMins: 35, costForTwo: 800, area: 'Central Market', pureVeg: false, emoji: '🍜', accent: '#0f766e', imageUrl: '/images/category-chinese.jpg', preview: true },
  { name: 'Sweet Tooth Studio', cuisines: ['Desserts', 'Beverages'], rating: 4.5, deliveryMins: 20, costForTwo: 400, area: 'Old Town', pureVeg: true, emoji: '🍰', accent: '#a21caf', imageUrl: '/images/category-desserts.jpg', preview: true },
  { name: 'Green Bowl Co.', cuisines: ['Healthy', 'Salads'], rating: 4.1, deliveryMins: 26, costForTwo: 500, area: 'Tech Park', pureVeg: true, emoji: '🥗', accent: '#4d7c0f', imageUrl: '/images/category-north-indian.jpg', preview: true },
];

export const categories = [
  { label: 'Biryani', query: 'Biryani', image: '/images/category-biryani.jpg' },
  { label: 'Burger', query: 'Burgers', image: '/images/category-burger.jpg' },
  { label: 'Pizza', query: 'Pizza', image: '/images/category-pizza.jpg' },
  { label: 'Chinese', query: 'Chinese', image: '/images/category-chinese.jpg' },
  { label: 'South Indian', query: 'South Indian', image: '/images/category-south-indian.jpg' },
  { label: 'North Indian', query: 'North Indian', image: '/images/category-north-indian.jpg' },
  { label: 'Desserts', query: 'Desserts', image: '/images/category-desserts.jpg' },
  { label: 'Drinks', query: 'Beverages', image: '/images/category-drinks.jpg' },
];
