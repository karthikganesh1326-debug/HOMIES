import React, { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { createStory } from './services/api'
import ImageCropEditor from './components/ImageCropEditor'

function AddStory() {
  const navigate = useNavigate()
  const [image, setImage] = useState(null)
  const [previewUrl, setPreviewUrl] = useState('')
  const [cropFile, setCropFile] = useState(null)
  const [reviewOpen, setReviewOpen] = useState(false)
  const [error, setError] = useState('')
  const [uploading, setUploading] = useState(false)

  useEffect(() => {
    if (!image) { setPreviewUrl(''); return undefined }
    const url = URL.createObjectURL(image)
    setPreviewUrl(url)
    return () => URL.revokeObjectURL(url)
  }, [image])

  function handleImage(event) {
    const selected = event.target.files?.[0]
    event.target.value = ''
    if (!selected) return
    setError('')
    setCropFile(selected)
  }

  function stageStory(croppedFile) {
    setImage(croppedFile)
    setCropFile(null)
    setReviewOpen(true)
  }

  function cancelReview() {
    if (uploading) return
    setReviewOpen(false)
    setImage(null)
  }

  async function uploadStory() {
    if (!image || uploading) return
    setUploading(true)
    setError('')
    try {
      const imageData = await new Promise((resolve, reject) => {
        const reader = new FileReader()
        reader.onload = () => resolve(reader.result)
        reader.onerror = () => reject(new Error('Could not read image'))
        reader.readAsDataURL(image)
      })
      await createStory(imageData)
      navigate('/home')
    } catch (uploadError) {
      setError(uploadError.message || 'Could not upload story.')
    } finally {
      setUploading(false)
    }
  }

  return <div className="story-item mt-1">
    <input type="file" accept="image/*" id="story-input" onChange={handleImage} style={{ display: 'none' }} disabled={uploading} />
    <label htmlFor="story-input">
      <div className="story-ring">
        {previewUrl ? <img src={previewUrl} alt="" className="story-img" /> : <div className="story-add-circle"><i className="bi bi-plus-lg"></i></div>}
      </div>
    </label>
    <span className="story-name">{previewUrl ? 'your story' : 'add story'}</span>
    {error && <span className="d-block text-danger small" role="alert">{error}</span>}
    {cropFile && <ImageCropEditor file={cropFile} fixedRatio={9 / 16} title="Adjust story" onCancel={() => setCropFile(null)} onApply={stageStory} />}
    {reviewOpen && previewUrl && <div className="position-fixed top-0 start-0 w-100 h-100 d-flex justify-content-center align-items-center" style={{ background: 'rgba(0,0,0,.65)', zIndex: 3000, padding: 16 }} onClick={cancelReview}>
      <div className="bg-white rounded-3 shadow p-3" style={{ width: 'min(460px, 96vw)', maxHeight: '94vh' }} onClick={event => event.stopPropagation()}>
        <h5 className="mb-3">Preview story</h5>
        <div className="d-flex justify-content-center"><img src={previewUrl} alt="Final story image preview" style={{ display: 'block', width: 'min(100%, 45vh)', maxHeight: '65vh', aspectRatio: '9 / 16', objectFit: 'contain', background: '#111' }} /></div>
        {error && <div className="text-danger small mt-2" role="alert">{error}</div>}
        <div className="d-flex justify-content-end gap-2 mt-3"><button type="button" className="btn btn-outline-secondary" onClick={cancelReview} disabled={uploading}>Cancel</button><button type="button" className="btn btn-primary" onClick={uploadStory} disabled={uploading}>{uploading ? 'Sharing…' : 'Share story'}</button></div>
      </div>
    </div>}
  </div>
}

export default AddStory
