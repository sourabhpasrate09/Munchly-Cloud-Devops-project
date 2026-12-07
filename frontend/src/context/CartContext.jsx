import { createContext, useContext, useEffect, useMemo, useReducer } from 'react';

const CartContext = createContext(null);
const STORAGE_KEY = 'munchly_cart';
const EMPTY = { restaurant: null, items: {} };

function load() {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY)) || EMPTY;
  } catch {
    return EMPTY;
  }
}

function reducer(state, action) {
  switch (action.type) {
    case 'ADD': {
      const { restaurant, item } = action;
      const current = state.items[item.id];
      return {
        restaurant: { id: restaurant.id, name: restaurant.name, emoji: restaurant.emoji, accent: restaurant.accent },
        items: {
          ...state.items,
          [item.id]: current
            ? { ...current, qty: Math.min(20, current.qty + 1) }
            : { id: item.id, name: item.name, price: item.price, veg: item.veg, qty: 1 },
        },
      };
    }
    case 'DEC': {
      const current = state.items[action.id];
      if (!current) return state;
      const items = { ...state.items };
      if (current.qty <= 1) delete items[action.id];
      else items[action.id] = { ...current, qty: current.qty - 1 };
      return Object.keys(items).length ? { ...state, items } : EMPTY;
    }
    case 'CLEAR':
      return EMPTY;
    default:
      return state;
  }
}

export function CartProvider({ children }) {
  const [state, dispatch] = useReducer(reducer, undefined, load);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  }, [state]);

  const value = useMemo(() => {
    const lines = Object.values(state.items);
    return {
      state,
      lines,
      count: lines.reduce((n, l) => n + l.qty, 0),
      subtotal: lines.reduce((sum, l) => sum + l.price * l.qty, 0),
      // Returns false when the cart belongs to a different restaurant (caller asks the user what to do).
      add: (restaurant, item) => {
        if (state.restaurant && state.restaurant.id !== restaurant.id) return false;
        dispatch({ type: 'ADD', restaurant, item });
        return true;
      },
      startNew: (restaurant, item) => {
        dispatch({ type: 'CLEAR' });
        dispatch({ type: 'ADD', restaurant, item });
      },
      dec: (id) => dispatch({ type: 'DEC', id }),
      clear: () => dispatch({ type: 'CLEAR' }),
    };
  }, [state]);

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>;
}

export const useCart = () => useContext(CartContext);
