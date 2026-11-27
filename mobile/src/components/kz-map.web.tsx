// Веб-версия карты: настоящая карта OpenStreetMap через Leaflet внутри iframe
import { createElement, useEffect, useMemo, useState } from 'react';
import type { Place } from '@/api/types';
import { OfflineMap } from './offline-map';

const COLORS: Record<string, string> = { NATURE: '#2E9E5B', CITY_SIGHT: '#0A8FB0', MONUMENT: '#C77F00' };

export function KzMap({ places, selectedId, onSelect, height }: {
  places: Place[]; selectedId?: string | null; onSelect: (id: string) => void; height: number;
}) {
  // Нет интернета — показываем встроенную офлайн-карту вместо OpenStreetMap
  const [online, setOnline] = useState(typeof navigator === 'undefined' ? true : navigator.onLine);
  useEffect(() => {
    const on = () => setOnline(true), off = () => setOnline(false);
    window.addEventListener('online', on); window.addEventListener('offline', off);
    return () => { window.removeEventListener('online', on); window.removeEventListener('offline', off); };
  }, []);
  useEffect(() => {
    const handler = (e: MessageEvent) => {
      if (e.data && e.data.type === 'qonaq-place') onSelect(e.data.id);
    };
    window.addEventListener('message', handler);
    return () => window.removeEventListener('message', handler);
  }, [onSelect]);

  const html = useMemo(() => {
    const pts = places.map((p) => ({ id: p.id, lat: p.lat, lng: p.lng, name: p.name, c: COLORS[p.type] ?? '#0A8FB0', sel: p.id === selectedId }));
    const sel = pts.find((p) => p.sel);
    return `<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<style>html,body,#m{margin:0;height:100%;font-family:sans-serif}.leaflet-tooltip{font-weight:600}</style></head>
<body><div id="m"></div><script>
var map=L.map('m',{zoomControl:false,attributionControl:true}).setView([48.0,67.0],4);
L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{attribution:'© OpenStreetMap',maxZoom:18}).addTo(map);
var pts=${JSON.stringify(pts)};
var b=[];
pts.forEach(function(p){
  var m=L.circleMarker([p.lat,p.lng],{radius:p.sel?12:8,color:'#fff',weight:p.sel?4:2,fillColor:p.c,fillOpacity:1}).addTo(map);
  m.bindTooltip(p.name,{direction:'top',offset:[0,-8]});
  m.on('click',function(){parent.postMessage({type:'qonaq-place',id:p.id},'*');});
  b.push([p.lat,p.lng]);
});
${sel ? `map.setView([${sel.lat},${sel.lng}],8);` : `if(b.length>1)map.fitBounds(b,{padding:[30,30]});`}
</script></body></html>`;
  }, [places, selectedId]);

  if (!online) return <OfflineMap places={places} selectedId={selectedId} onSelect={onSelect} height={height} />;
  return createElement('iframe', {
    srcDoc: html,
    title: 'Карта Казахстана',
    style: { width: '100%', height, border: 0, display: 'block' },
  });
}
