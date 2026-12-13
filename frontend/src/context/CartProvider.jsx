import { useEffect, useMemo, useState } from 'react';
import partsShowcaseImg from '../assets/images/parts-showcase.jpg';
import { resolveMediaUrl } from '../services/apiClient';
import { CartContext } from './cartContext';

const STORAGE_KEY = 'autocare_cart_items';

function loadInitialCart() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function CartProvider({ children }) {
  const [items, setItems] = useState(loadInitialCart);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(items));
    } catch {
      // Ignore storage quota errors
    }
  }, [items]);

  const value = useMemo(() => {
    const addItem = (product, quantity = 1) => {
      const availableStock = Math.max(0, Number(product.stockQuantity ?? product.stock ?? 0));
      if (availableStock <= 0) return;

      const resolvedImg = product.imageUrl
        ? resolveMediaUrl(product.imageUrl)
        : product.image
          ? resolveMediaUrl(product.image)
          : partsShowcaseImg;

      setItems((prev) => {
        const existing = prev.find((item) => item.id === product.id);
        if (existing) {
          return prev.map((item) =>
            item.id === product.id
              ? {
                  ...item,
                  price: product.price,
                  stock: availableStock,
                  image: resolvedImg,
                  quantity: Math.min((item.quantity || 1) + quantity, availableStock),
                }
              : item,
          );
        }
        return [
          ...prev,
          {
            id: product.id,
            name: product.name,
            sku: product.sku,
            price: product.price,
            image: resolvedImg,
            category: product.category,
            stock: availableStock,
            quantity: Math.min(Math.max(1, quantity), availableStock),
          },
        ];
      });
    };

    const updateQuantity = (id, quantity) => {
      if (quantity <= 0) {
        setItems((prev) => prev.filter((item) => item.id !== id));
        return;
      }
      setItems((prev) =>
        prev.map((item) =>
          item.id === id
            ? { ...item, quantity: Math.min(quantity, item.stock || 99) }
            : item,
        ),
      );
    };

    const removeItem = (id) => {
      setItems((prev) => prev.filter((item) => item.id !== id));
    };

    const clearCart = () => setItems([]);

    const itemCount = items.reduce((sum, item) => sum + item.quantity, 0);
    const subtotal = items.reduce(
      (sum, item) => sum + Number(item.price || 0) * item.quantity,
      0,
    );

    return {
      items,
      itemCount,
      subtotal,
      addItem,
      updateQuantity,
      removeItem,
      clearCart,
    };
  }, [items]);

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>;
}
