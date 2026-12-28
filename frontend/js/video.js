// Videos tutoriales: enlaces de YouTube.

// Videos de las lecciones base. Cambia o agrega enlaces aquí (la clave es el slug de la lección).
export const BASE_VIDEOS = {
  var: "https://www.youtube.com/watch?v=aqz-KE-bpKQ", // video de relleno para probar
};

export const youtubeId = (url) =>
  /(?:youtube\.com\/(?:watch\?(?:.*&)?v=|shorts\/)|youtu\.be\/)([\w-]{11})/.exec(url || "")?.[1] || null;
