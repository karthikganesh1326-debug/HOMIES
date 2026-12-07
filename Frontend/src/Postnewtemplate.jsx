import React, { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { createPost } from './services/api'
import ImageCropEditor from './components/ImageCropEditor'

function Postnewtemplate() {

  const [image, setImage] = useState(null)
  const [postImage, setPostImage] = useState(null)
  const [postImageUrl, setPostImageUrl] = useState("")
  const [imageUrl, setImageUrl] = useState("")
  const [cropOpen, setCropOpen] = useState(false)
  const [caption, setCaption] = useState("")

   let navigate = useNavigate()




  useEffect(() => {
    if (!image) { setImageUrl(""); return }
    const url = URL.createObjectURL(image)
    setImageUrl(url)
    return () => URL.revokeObjectURL(url)
  }, [image])

  useEffect(() => {
    if (!postImage) { setPostImageUrl(""); return }
    const url = URL.createObjectURL(postImage)
    setPostImageUrl(url)
    return () => URL.revokeObjectURL(url)
  }, [postImage])

  function handleImage(event) {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file) return
    setImage(file)
    setPostImage(null)
    setCropOpen(true)
  }


  async function handlePost(event) {

    event.preventDefault()

    try {
      const uploadImage = postImage || image
      const imageData = uploadImage
        ? await new Promise((resolve, reject) => {
            const reader = new FileReader()
            reader.onload = () => resolve(reader.result)
            reader.onerror = () => reject(new Error('Could not read image'))
            reader.readAsDataURL(uploadImage)
          })
          : '/assets/cr7.jpg'
      const originalImageData = image
        ? await new Promise((resolve, reject) => {
            const reader = new FileReader()
            reader.onload = () => resolve(reader.result)
            reader.onerror = () => reject(new Error('Could not read original image'))
            reader.readAsDataURL(image)
          })
        : imageData
      await createPost({ image: imageData, originalImage: originalImageData, caption })
      navigate('/home')
    } catch (error) {
      window.alert(error.message)
    }

  }





  return (
    <div className="container mt-5">

      <div
        className="card mx-auto shadow"
        style={{ maxWidth: "500px" }}
      >

        <div className="card-header text-center">
          <h4>Create Post</h4>
        </div>


        <div className="card-body">

          <form onSubmit={handlePost}>

            {/* Image */}
            <div className="mb-3">

              <label className="form-label">
                Select Image
              </label>

              <input
                type="file"
                accept="image/*"
                className="form-control"
                onChange={handleImage}
              />

            </div>


            {/* Image preview */}
            {image && (
              <div className="mb-3">

                <img
                  src={postImageUrl || imageUrl}
                  alt=""
                  className="img-fluid rounded"
                  style={{
                    maxHeight: "300px",
                    width: "100%",
                    objectFit: "contain"
                  }}
                />

              </div>
            )}

            {cropOpen && image && <ImageCropEditor file={image} onCancel={() => { setCropOpen(false); setImage(null); setPostImage(null) }} onApply={async cropped => { setPostImage(cropped); setCropOpen(false) }} />}


            {/* Caption */}
            <div className="mb-3">

              <label className="form-label">
                Caption
              </label>

              <textarea
                className="form-control"
                rows="3"
                placeholder="Write a caption..."
                value={caption}
                onChange={(e) => setCaption(e.target.value)}
              />

            </div>


            {/* Post button */}
            <button
              type="submit"
              className="btn btn-primary w-100"
            >
              Post
            </button>

          </form>

        </div>

      </div>

    </div>
  )
}

export default Postnewtemplate
