import React from 'react'
import Storytemplate from './Storytemplate'
import { useState, useEffect, useRef } from 'react'
import AddStory from './AddStory'
import { getCurrentUser, getStories, deleteStory, submitReport } from './services/api'

const STORY_DURATION_MS = 5000

function Story() {

  const [stories, setstories] = useState([])

  const [stimg, setstimg] = useState(false)

  const [cureentindex, setindex] = useState(0)
  const [currentUserId, setCurrentUserId] = useState(null)
  const currentUserIdRef = useRef(null)
  const [storyOptionsOpen, setStoryOptionsOpen] = useState(false)
  const [deletingStory, setDeletingStory] = useState(false)
  const [storyDeleteError, setStoryDeleteError] = useState("")


  useEffect(() => {
    let active = true
    const loadStories = () => getStories().then(data => {
      if (!active) return
      const groups = new Map()
      data.forEach(story => {
        const key = Number(story.user.id)
        if (!groups.has(key)) groups.set(key, { id: key, user: story.user, image: story.image, stories: [], isOwn: key === Number(currentUserIdRef.current) })
        groups.get(key).stories.push(story)
      })
      setstories(Array.from(groups.values()).map(group => ({ ...group, image: group.user.profile || "/assets/default1.jpeg" })).sort((a, b) => Number(b.isOwn) - Number(a.isOwn)))
    }).catch(console.error)
    getCurrentUser().then(user => { if (active) { currentUserIdRef.current = user.id; setCurrentUserId(user.id); loadStories() } }).catch(console.error)
    window.addEventListener('homie:follow-changed', loadStories)
    window.addEventListener('homie:stories-changed', loadStories)
    return () => {
      active = false
      window.removeEventListener('homie:follow-changed', loadStories)
      window.removeEventListener('homie:stories-changed', loadStories)
    }
  }, [])


  


  function showstory(index) {

    setindex(index)
    setStoryIndex(0)
    setStoryOptionsOpen(false)
    setStoryDeleteError("")

    setstimg(true)

  }


  function close() {

    setstimg(false)
    setStoryOptionsOpen(false)

  }

  async function deleteCurrentStory() {
    if (!currentstory || Number(currentstory.user.id) !== Number(currentUserId)) return
    if (!window.confirm("Delete this story?")) return

    setStoryDeleteError("")
    setDeletingStory(true)
    try {
      await deleteStory(currentstory.id)
      const remainingStories = stories.map(group => ({ ...group, stories: group.stories.filter(story => story.id !== currentstory.id) })).filter(group => group.stories.length)
      setstories(remainingStories)
      setStoryOptionsOpen(false)
      if (!currentGroup || !currentGroup.stories.some(story => story.id !== currentstory.id)) {
        if (remainingStories.length === 0) {
          setstimg(false)
          setindex(0)
          setStoryIndex(0)
        } else {
          setindex(Math.min(cureentindex, remainingStories.length - 1))
          setStoryIndex(0)
        }
      } else {
        setStoryIndex(Math.min(storyIndex, currentGroup.stories.length - 2))
      }
    } catch (error) {
      setStoryDeleteError(error.message || "Could not delete this story.")
    } finally {
      setDeletingStory(false)
    }
  }

  async function reportCurrentStory() {
    if (!currentstory || isOwnStory) return
    const reason = window.prompt("Report reason: SPAM, HARASSMENT, INAPPROPRIATE_CONTENT, IMPERSONATION, FAKE_ACCOUNT, OTHER", "SPAM")
    if (!reason) return
    try { await submitReport("STORY", currentstory.id, reason.trim().toUpperCase()); setStoryOptionsOpen(false); window.alert("Report submitted for review.") }
    catch (error) { setStoryDeleteError(error.message || "Could not submit report.") }
  }


  const [storyIndex, setStoryIndex] = useState(0)
  const currentGroup = stories[cureentindex]
  const currentstory = currentGroup?.stories?.[storyIndex]
const isOwnStory = currentstory && Number(currentstory.user.id) === Number(currentUserId)

  function nextstory() {
    if (!currentGroup) return
    if (storyIndex < currentGroup.stories.length - 1) setStoryIndex(storyIndex + 1)
    else if (cureentindex < stories.length - 1) { setindex(cureentindex + 1); setStoryIndex(0) }
    else setstimg(false)
  }

useEffect(() => {

  if (!stimg || !currentstory) {
    return
  }

  const timer = setTimeout(() => {

    nextstory()

  }, STORY_DURATION_MS)

  return () => {
    clearTimeout(timer)
  }

}, [stimg, cureentindex, storyIndex, stories])


  function prevstory() {

    if (storyIndex > 0) setStoryIndex(storyIndex - 1)
    else if (cureentindex > 0) { setindex(cureentindex - 1); setStoryIndex(stories[cureentindex - 1].stories.length - 1) }

  }


  const storydata = stories.map((story, index) => (

    <Storytemplate

      key={story.id}

      story={story}

      index={index}

      showstory={showstory}

    />

  ))




  return (

    <div className='d-flex'>

      <AddStory />

      <div className="story-scroll">

        {storydata}

      </div>


      {stimg && currentstory && (

        <div className="story-view d-flex flex-nowrap" key={currentstory.id}>

          {/* progress bar */}

          <div className="story-progress">
            {currentGroup.stories.map((story, index) => (
              <div className="story-progress-track" key={story.id}>
                <div
                  className={`story-progress-fill ${index < storyIndex ? 'story-progress-complete' : index === storyIndex ? 'story-progress-current' : ''}`}
                  style={index === storyIndex ? { animationDuration: `${STORY_DURATION_MS}ms` } : undefined}
                />
              </div>
            ))}

          </div>


          {/* header */}

          <div className="story-header">

            <div
              className="d-flex align-items-center"
              onClick={() =>
                window.location.href =
                `/userprofile/${currentstory.user.id}`
              }
            >

              <img
                src={currentstory.user.profile}
                alt=""
                className="story-profile"
              />

              <span className="text-white ms-2">

                {currentstory.user.username}

              </span>

            </div>

            <div className="position-relative">
              <button
                onClick={() => {
                  setStoryDeleteError("")
                  setStoryOptionsOpen(value => !value)
                }}
                className="btn text-white"
                aria-label="Story options"
                title="Story options"
              >
                <i className="bi bi-three-dots"></i>
              </button>

              {storyOptionsOpen && <div
                className="position-absolute bg-white border rounded-3 shadow overflow-hidden"
                style={{ top: "calc(100% + 4px)", left: 0, width: "min(160px, calc(100vw - 32px))", zIndex: 10003 }}
                onClick={event => event.stopPropagation()}
              >
                {isOwnStory ? <button type="button" className="btn w-100 rounded-0 py-2 text-danger fw-semibold border-bottom" onClick={deleteCurrentStory} disabled={deletingStory}>
                  {deletingStory ? "Deleting…" : "Delete"}
                </button> : <button type="button" className="btn w-100 rounded-0 py-2 border-bottom" onClick={reportCurrentStory} disabled={deletingStory}>Report story</button>}
                <button type="button" className="btn w-100 rounded-0 py-2" onClick={() => setStoryOptionsOpen(false)} disabled={deletingStory}>Cancel</button>
                {storyDeleteError && <div className="text-danger small px-2 pb-2">{storyDeleteError}</div>}
              </div>}
            </div>


            <button
              onClick={close}
              className="btn text-white ms-auto"
            >

              <i className="bi bi-x-lg"></i>

            </button>

          </div>


          {/* story */}

          <div className="story-image-container">


            <button
              onClick={prevstory}
              className="btn text-white"
            >

              <i className="bi bi-chevron-left"></i>

            </button>


            <img
              src={currentstory.image}
              alt=""
              className="story-full-img"
            />


            <button
              onClick={nextstory}
              className="btn text-white"
            >

              <i className="bi bi-chevron-right"></i>

            </button>


          </div>

        </div>

      )}

    </div>

  )
}

export default Story
