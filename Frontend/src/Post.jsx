import React, { useCallback, useEffect, useRef, useState } from 'react'
import Postcard from './Postcard'
import { getPosts, getCurrentUser } from './services/api'

function Post({following , setfollowing}) {

    const [posts , setposts] = useState([]);
    const [load , setload] = useState(true);
    const [currentUserId, setCurrentUserId] = useState(null)
    const [loadError, setLoadError] = useState("")
    const requestId = useRef(0)

    const refreshPosts = useCallback(async () => {
        const request = ++requestId.current
        setload(true)
        setLoadError("")
        try {
            const [data, user] = await Promise.all([getPosts(), getCurrentUser()])
            if (request !== requestId.current) return
            const uniquePosts = Array.from(new Map((data || []).map(post => [post.id, post])).values())
            setposts(uniquePosts)
            setCurrentUserId(user.id)
        } catch (err) {
            if (request === requestId.current) setLoadError(err.message || "Could not refresh posts.")
        } finally {
            if (request === requestId.current) setload(false)
        }
    }, [])

    useEffect(() => {
        refreshPosts()
        window.addEventListener('homie:home-refresh', refreshPosts)
        return () => window.removeEventListener('homie:home-refresh', refreshPosts)
    }, [refreshPosts])


function deletepost(id){

const filterpost = posts.filter((post)=>post.id !=id)    
setposts(filterpost)
}


const Postcards = posts.map((post)=>(
   
    <Postcard
        key = {post.id}
        post = {post}
        deletepost = {deletepost}
        currentUserId={currentUserId}
        following={following}
        setfollowing={setfollowing}
    
    
    />
))



if(load){
  return(
    <>
    <div className="loader-container">
    <img className='loader-gif'
     src="/assets/load.gif" alt="" />
     </div>
    </>
  )
}

  return (
    <div>
        {loadError && <div className="alert alert-danger mx-auto" role="alert">{loadError}</div>}
        {!loadError && posts.length === 0 && <div className="text-center text-secondary py-5">No posts yet.</div>}
        {Postcards}
    </div>
  )
}

export default Post
