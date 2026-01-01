import React, { useState, useEffect } from 'react';
import axios from 'axios';
import { Package, RefreshCw, ShoppingCart, AlertCircle, CheckCircle, Clock } from 'lucide-react';

const API_URL = "http://localhost:8080/api/v1";

function App() {
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(false);

  // 1. Function to Place Order
  const placeOrder = async () => {
    setLoading(true);
    try {
      // Hardcoded item for demo purposes
      const orderData = {
        item: "Laptop",
        quantity: 1,
        price: 999.00
      };

      const response = await axios.post(`${API_URL}/orders`, orderData);

      // The backend returns a string like "Order placed successfully! Order ID: 15"
      // We need to extract that ID to track it.
      // *Note: In a real app, backend should return JSON object { id: 15, status: "PENDING" }*
      // For now, let's just re-fetch the order if we parsed the ID, or just rely on the user refreshing.

      // Let's cheat a bit for the demo: parse the ID from the string string response
      // Assuming response.data is "Order placed successfully! Order ID: 101"
      const msg = response.data;
      const id = msg.split(": ")[1];

      if(id) {
        // Add to our local list to track
        const newOrder = { id: id, item: "Laptop", status: "PENDING", price: 999.00 };
        setOrders(prev => [newOrder, ...prev]);
      }

    } catch (error) {
      console.error("Error placing order", error);
      alert("Failed to place order");
    } finally {
      setLoading(false);
    }
  };

  // 2. Polling Logic (The "Real-Time" Magic)
  // This checks the status of all visible orders every 2 seconds
  useEffect(() => {
    const interval = setInterval(async () => {
      if (orders.length === 0) return;

      const updatedOrders = await Promise.all(orders.map(async (order) => {
        // Only poll if it's still pending
        if (order.status === 'PENDING') {
          try {
            const res = await axios.get(`${API_URL}/orders/${order.id}`);
            return { ...order, status: res.data.status };
          } catch (e) {
            return order;
          }
        }
        return order;
      }));

      setOrders(updatedOrders);
    }, 2000); // Poll every 2 seconds

    return () => clearInterval(interval);
  }, [orders]);

  return (
    <div className="min-h-screen bg-gray-900 text-white p-10 font-sans">
      <div className="max-w-4xl mx-auto">

        {/* Header */}
        <header className="mb-10 flex items-center justify-between">
          <div>
            <h1 className="text-3xl font-bold flex items-center gap-3 text-blue-400">
              <Package size={32} /> StreamScale
            </h1>
            <p className="text-gray-400 mt-2">Event-Driven Microservices Demo</p>
          </div>
          <div className="flex gap-4">
             <div className="bg-gray-800 px-4 py-2 rounded-lg border border-gray-700">
                <span className="text-sm text-gray-400">Inventory Status</span>
                <div className="flex items-center gap-2 text-green-400 font-bold">
                   <div className="w-2 h-2 bg-green-500 rounded-full animate-pulse"></div>
                   System Online
                </div>
             </div>
          </div>
        </header>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-8">

          {/* LEFT: Product Card */}
          <div className="bg-gray-800 p-6 rounded-2xl border border-gray-700 shadow-xl">
            <div className="bg-gray-700 h-48 rounded-xl mb-4 flex items-center justify-center">
              <Package size={64} className="text-gray-500" />
            </div>
            <div className="flex justify-between items-start mb-4">
              <div>
                <h2 className="text-2xl font-bold">High-End Laptop</h2>
                <p className="text-gray-400">Model X1 - 16GB RAM</p>
              </div>
              <span className="text-2xl font-bold text-white">$999.00</span>
            </div>
            <button
              onClick={placeOrder}
              disabled={loading}
              className="w-full bg-blue-600 hover:bg-blue-500 disabled:bg-blue-900 text-white font-bold py-4 rounded-xl transition-all flex items-center justify-center gap-2"
            >
              {loading ? <RefreshCw className="animate-spin" /> : <ShoppingCart />}
              {loading ? "Processing..." : "Buy Now (Async)"}
            </button>
            <p className="text-xs text-gray-500 mt-3 text-center">
              *Clicking this sends a Kafka event. Watch the status on the right.*
            </p>
          </div>

          {/* RIGHT: Live Order Feed */}
          <div className="bg-gray-800 p-6 rounded-2xl border border-gray-700 h-full">
            <h3 className="text-xl font-bold mb-4 flex items-center gap-2">
              <Clock size={20} className="text-blue-400" /> Live Order Stream
            </h3>

            <div className="space-y-3">
              {orders.length === 0 && (
                <div className="text-center text-gray-500 py-10 border-2 border-dashed border-gray-700 rounded-xl">
                  No orders yet. Place one!
                </div>
              )}

              {orders.map((order, index) => (
                <div key={index} className="bg-gray-900 p-4 rounded-xl border border-gray-700 flex items-center justify-between animate-in fade-in slide-in-from-bottom-3">
                  <div>
                    <p className="font-bold text-lg">Order #{order.id}</p>
                    <p className="text-sm text-gray-400">{order.item}</p>
                  </div>

                  {/* Status Badge */}
                  <div className={`px-4 py-2 rounded-full font-bold flex items-center gap-2 text-sm
                    ${order.status === 'PENDING' ? 'bg-yellow-900/30 text-yellow-400 border border-yellow-700/50' : ''}
                    ${order.status === 'CONFIRMED' ? 'bg-green-900/30 text-green-400 border border-green-700/50' : ''}
                    ${order.status === 'CANCELLED' ? 'bg-red-900/30 text-red-400 border border-red-700/50' : ''}
                  `}>
                    {order.status === 'PENDING' && <RefreshCw size={14} className="animate-spin" />}
                    {order.status === 'CONFIRMED' && <CheckCircle size={14} />}
                    {order.status === 'CANCELLED' && <AlertCircle size={14} />}
                    {order.status}
                  </div>
                </div>
              ))}
            </div>
          </div>

        </div>
      </div>
    </div>
  );
}

export default App;