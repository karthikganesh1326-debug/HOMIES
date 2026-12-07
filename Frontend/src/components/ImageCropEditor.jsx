import React, { useEffect, useRef, useState } from 'react'

const RATIOS = { square: 1, portrait: 4 / 5, landscape: 1.91, story: 9 / 16 }

export default function ImageCropEditor({ file, onCancel, onApply, fixedRatio = null, title = 'Adjust image' }) {
  const frameRef = useRef(null)
  const dragOrigin = useRef(null)
  const [frameSize, setFrameSize] = useState({ width: 0, height: 0 })
  const [dimensions, setDimensions] = useState(null)
  const [imageUrl, setImageUrl] = useState('')
  const [imageLoadError, setImageLoadError] = useState('')
  const [zoom, setZoom] = useState(1)
  const [position, setPosition] = useState({ x: 0, y: 0 })
  const [dragging, setDragging] = useState(false)
  const [ratio, setRatio] = useState('original')
  const [fitMode, setFitMode] = useState('fill')
  const [applying, setApplying] = useState(false)
  const ratioValue = fixedRatio || (ratio === 'original' ? dimensions && dimensions.width / dimensions.height : RATIOS[ratio])

  useEffect(() => {
    if (!file) { setImageUrl(''); setDimensions(null); return undefined }
    let active = true
    const url = URL.createObjectURL(file)
    const probe = new Image()
    setDimensions(null)
    setImageLoadError('')
    setImageUrl(url)
    probe.onload = () => {
      if (active && probe.naturalWidth && probe.naturalHeight) setDimensions({ width: probe.naturalWidth, height: probe.naturalHeight })
      else if (active) setImageLoadError('Could not load the selected image.')
    }
    probe.onerror = () => { if (active) setImageLoadError('Could not load the selected image. Choose a JPG or PNG image and try again.') }
    probe.src = url
    return () => {
      active = false
      probe.onload = null
      probe.onerror = null
      URL.revokeObjectURL(url)
    }
  }, [file])
  useEffect(() => {
    const frame = frameRef.current
    if (!frame) return undefined
    const update = () => setFrameSize({ width: frame.clientWidth, height: frame.clientHeight })
    update()
    const observer = new ResizeObserver(update)
    observer.observe(frame)
    return () => observer.disconnect()
  }, [ratioValue])

  const baseScale = dimensions && frameSize.width && frameSize.height
    ? (fitMode === 'fill'
      ? Math.max(frameSize.width / dimensions.width, frameSize.height / dimensions.height)
      : Math.min(frameSize.width / dimensions.width, frameSize.height / dimensions.height))
    : 1

  function clampPosition(nextZoom, current) {
    if (!dimensions || !frameSize.width || !frameSize.height) return current
    const scaledWidth = dimensions.width * baseScale * nextZoom
    const scaledHeight = dimensions.height * baseScale * nextZoom
    const maxX = Math.max(0, (scaledWidth - frameSize.width) / 2)
    const maxY = Math.max(0, (scaledHeight - frameSize.height) / 2)
    return { x: Math.max(-maxX, Math.min(maxX, current.x)), y: Math.max(-maxY, Math.min(maxY, current.y)) }
  }

  function beginDrag(event) {
    event.preventDefault()
    event.currentTarget.setPointerCapture(event.pointerId)
    dragOrigin.current = { x: event.clientX - position.x, y: event.clientY - position.y }
    setDragging(true)
  }

  function moveDrag(event) {
    if (!dragging || !dragOrigin.current) return
    setPosition(clampPosition(zoom, { x: event.clientX - dragOrigin.current.x, y: event.clientY - dragOrigin.current.y }))
  }

  async function apply() {
    if (!imageUrl || !dimensions || !frameSize.width || applying) return
    setApplying(true)
    try {
      const image = new Image()
      image.src = imageUrl
      await image.decode()
      if (!image.naturalWidth || !image.naturalHeight) throw new Error('The selected image could not be decoded.')
      const outputRatio = fixedRatio || ratioValue || dimensions.width / dimensions.height
      const outWidth = Math.min(1600, Math.max(320, Math.round(outputRatio * 1000)))
      const outHeight = Math.round(outWidth / outputRatio)
      const scale = baseScale * zoom
      const renderedWidth = dimensions.width * scale
      const renderedHeight = dimensions.height * scale
      const outputScale = outWidth / frameSize.width
      const canvas = document.createElement('canvas')
      canvas.width = outWidth
      canvas.height = outHeight
      const context = canvas.getContext('2d')
      if (!context) throw new Error('Image editing is unavailable in this browser.')
      context.fillStyle = '#000'
      context.fillRect(0, 0, outWidth, outHeight)
      context.drawImage(image,
        ((frameSize.width - renderedWidth) / 2 + position.x) * outputScale,
        ((frameSize.height - renderedHeight) / 2 + position.y) * outputScale,
        renderedWidth * outputScale,
        renderedHeight * outputScale)
      const blob = await new Promise((resolve, reject) => canvas.toBlob(value => value ? resolve(value) : reject(new Error('Could not crop image')), file.type || 'image/jpeg', 0.94))
      await onApply(new File([blob], file.name, { type: blob.type }))
    } catch (error) {
      setImageLoadError(error.message || 'Could not process the selected image.')
    } finally {
      setApplying(false)
    }
  }

  const frameWidth = fixedRatio ? `min(100%, ${55 * fixedRatio}vh)` : `min(100%, ${55 * (ratioValue || 1)}vh)`

  return <div className="position-fixed top-0 start-0 w-100 h-100 d-flex justify-content-center align-items-center" style={{ background: 'rgba(0,0,0,.65)', zIndex: 3000, padding: 16 }} onClick={onCancel}>
    <div className="bg-white rounded-3 shadow p-3 crop-editor-dialog" style={{ width: 'min(620px, 96vw)', maxHeight: '94vh', overflowY: 'auto' }} onClick={event => event.stopPropagation()}>
      <h5 className="mb-3">{title}</h5>
      <div ref={frameRef} onPointerDown={beginDrag} onPointerMove={moveDrag} onPointerUp={() => setDragging(false)} onPointerCancel={() => setDragging(false)} onLostPointerCapture={() => setDragging(false)} style={{ width: frameWidth, aspectRatio: `${ratioValue || 1}`, maxHeight: '55vh', margin: '0 auto', background: '#111', position: 'relative', overflow: 'hidden', touchAction: 'none', cursor: dragging ? 'grabbing' : 'grab' }}>
        {dimensions && frameSize.width > 0 && <img key={imageUrl} src={imageUrl} alt="Image crop preview" draggable="false" onError={() => setImageLoadError('Could not display the selected image. Please select it again.')} style={{ position: 'absolute', left: `calc(50% + ${position.x}px)`, top: `calc(50% + ${position.y}px)`, width: `${dimensions.width * baseScale}px`, height: `${dimensions.height * baseScale}px`, maxWidth: 'none', maxHeight: 'none', display: 'block', opacity: 1, visibility: 'visible', transform: `translate(-50%, -50%) scale(${zoom})`, transformOrigin: 'center center', userSelect: 'none', pointerEvents: 'none' }} />}
        {!dimensions && !imageLoadError && <span className="position-absolute top-50 start-50 translate-middle text-white small">Loading image…</span>}
      </div>
      {imageLoadError && <div className="text-danger small mt-2" role="alert">{imageLoadError}</div>}
      {!fixedRatio && <div className="d-flex flex-wrap align-items-center gap-2 mt-3">{[['original', 'Original'], ['square', 'Square'], ['portrait', 'Portrait'], ['landscape', 'Landscape']].map(([value, label]) => <button key={value} type="button" className={`btn btn-sm ${ratio === value ? 'btn-primary' : 'btn-outline-secondary'}`} onClick={() => { setRatio(value); setPosition({ x: 0, y: 0 }) }}>{label}</button>)}</div>}
      {fixedRatio && <div className="d-flex flex-wrap gap-2 mt-3"><button type="button" className={`btn btn-sm ${fitMode === 'fit' ? 'btn-primary' : 'btn-outline-secondary'}`} onClick={() => { setFitMode('fit'); setPosition({ x: 0, y: 0 }); setZoom(1) }}>Fit</button><button type="button" className={`btn btn-sm ${fitMode === 'fill' ? 'btn-primary' : 'btn-outline-secondary'}`} onClick={() => { setFitMode('fill'); setPosition({ x: 0, y: 0 }); setZoom(1) }}>Fill</button></div>}
      <label className="form-label mt-3 mb-1">Zoom</label>
      <input aria-label="Zoom image" type="range" min="1" max="3" step="0.01" value={zoom} className="form-range" onChange={event => { const next = Number(event.target.value); setZoom(next); setPosition(current => clampPosition(next, current)) }} />
      <div className="d-flex justify-content-between mt-2">
        <button type="button" className="btn btn-outline-secondary" onClick={() => { setZoom(1); setPosition({ x: 0, y: 0 }) }}>Reset</button>
        <div className="d-flex gap-2"><button type="button" className="btn btn-outline-secondary" onClick={onCancel} disabled={applying}>Cancel</button><button type="button" className="btn btn-primary" onClick={apply} disabled={!dimensions || !frameSize.width || applying}>{applying ? 'Applying…' : 'Apply'}</button></div>
      </div>
    </div>
  </div>
}
