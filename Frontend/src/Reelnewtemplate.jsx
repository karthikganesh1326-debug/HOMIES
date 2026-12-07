import React, { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { createReel } from './services/api'


function Reelnewtemplate() {

  const MAX_REEL_SIZE = 100 * 1024 * 1024

  const [reel, setreel] = useState(null)
  const [caption, setcaption] = useState("")
  const [error, seterror] = useState("")


     let navigate = useNavigate()

  function handlevideo(event) {
    const selectedVideo = event.target.files[0]
    if (selectedVideo && selectedVideo.size > MAX_REEL_SIZE) {
      setreel(null)
      seterror('Video uploads must be 100 MB or smaller.')
      event.target.value = ''
      return
    }
    seterror('')
    setreel(selectedVideo || null)
  }


  async function handlereel(event) {

    event.preventDefault()
    if (!reel) {
      seterror('Select a video first.')
      return
    }
    try {
      seterror('')
      await createReel(reel, caption)
      navigate('/home')
    } catch (error) {
      seterror(error.message)
    }
  }

  const reelmemo = useMemo(()=>{
    return reel ? URL.createObjectURL(reel) : null
  },[reel])

  useEffect(() => () => {
    if (reelmemo) URL.revokeObjectURL(reelmemo)
  }, [reelmemo])


  return (
    <div className="container mt-5">

      <div
        className="card mx-auto shadow"
        style={{ maxWidth: "500px" }}
      >

        {/* Header */}
        <div className="card-header text-center">
          <h4>Create Reel</h4>
        </div>


        <div className="card-body">

          <form onSubmit={handlereel}>

            {/* Video */}
            <div className="mb-3">

              <label className="form-label">
                Select Video
              </label>

              <input
                type="file"
                accept="video/*"
                className="form-control"
                onChange={handlevideo}
              />

              {error && <p className="text-danger small mt-2 mb-0">{error}</p>}

            </div>


            {/* Video Preview */}
            {reel && (
              <div className="mb-3">

                <video
                  src={reelmemo}
                  controls
                  className="w-100 rounded"
                  style={{
                    maxHeight: "400px",
                    objectFit: "cover"
                  }}
                />

              </div>
            )}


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
                onChange={(event) =>
                  setcaption(event.target.value)
                }
              />

            </div>


            {/* Button */}
            <button
              type="submit"
              className="btn btn-primary w-100"
            >
              Post Reel
            </button>

          </form>

        </div>

      </div>

    </div>
  )
}

export default Reelnewtemplate
