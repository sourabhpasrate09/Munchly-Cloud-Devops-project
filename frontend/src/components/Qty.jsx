import { Minus, Plus } from 'lucide-react';

export default function Qty({ qty, onInc, onDec, small = false }) {
  return (
    <div className={`qty ${small ? 'qty-sm' : ''}`}>
      <button type="button" onClick={onDec} aria-label="Remove one"><Minus size={14} /></button>
      <span aria-live="polite">{qty}</span>
      <button type="button" onClick={onInc} aria-label="Add one"><Plus size={14} /></button>
    </div>
  );
}
