import React from 'react'
import Feed from './Feed'
import Suggestions from './Suggestions'


function Layout({following , setfollowing}) {



       
  

  return (
    <div className="d-flex vh-100 homie-layout">
        <div className='homie-feed-column'><Feed following={following}
                                      setfollowing={setfollowing} /></div>
                                      
        <div className='homie-suggestions-column'><Suggestions following={following}
                                            setfollowing={setfollowing} /></div>
    </div>
  )
}

export default Layout
