export default function VegMark({ veg }) {
  return (
    <span className={`veg-mark ${veg ? 'veg' : 'nonveg'}`} title={veg ? 'Vegetarian' : 'Non-vegetarian'}>
      <span />
    </span>
  );
}
