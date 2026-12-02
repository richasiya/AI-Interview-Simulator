import {
  BarElement,
  CategoryScale,
  Chart as ChartJS,
  Filler,
  Legend,
  LinearScale,
  LineElement,
  PointElement,
  Tooltip,
} from "chart.js";
import { Bar, Line } from "react-chartjs-2";
import Card from "./Card.jsx";

ChartJS.register(
  BarElement,
  CategoryScale,
  Filler,
  Legend,
  LinearScale,
  LineElement,
  PointElement,
  Tooltip,
);

export default function AnalyticsChart({
  title,
  description,
  type,
  data,
  emptyMessage,
  height = 300,
}) {
  const Chart = type === "bar" ? Bar : Line;
  const isHorizontalBar = type === "bar";
  const scoreAxis = {
    min: 0,
    max: 10,
    ticks: { color: "#a49caf", stepSize: 2 },
    grid: { color: "rgba(255, 255, 255, 0.07)" },
  };
  const categoryAxis = {
    ticks: { color: "#c5bdcf", autoSkip: true, maxRotation: 0 },
    grid: { display: false },
  };
  const options = {
    indexAxis: isHorizontalBar ? "y" : "x",
    responsive: true,
    maintainAspectRatio: false,
    interaction: { intersect: false, mode: "index" },
    plugins: {
      legend: { display: false },
      tooltip: {
        callbacks: {
          label: (context) => {
            const score = isHorizontalBar ? context.parsed.x : context.parsed.y;
            return `Average score: ${Number(score).toFixed(1)} / 10`;
          },
        },
      },
    },
    scales: isHorizontalBar
      ? { x: scoreAxis, y: categoryAxis }
      : { x: categoryAxis, y: scoreAxis },
  };

  return (
    <Card eyebrow="PERFORMANCE" title={title} className="analytics-chart-card">
      <p className="analytics-chart__description">{description}</p>
      {data.labels.length ? (
        <div className="analytics-chart" style={{ height }}>
          <Chart data={data} options={options} />
        </div>
      ) : (
        <div className="analytics-chart__empty">{emptyMessage}</div>
      )}
    </Card>
  );
}
